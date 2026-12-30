package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.entity.RefreshToken;
import com.suryadeep.openshop.entity.User;
import com.suryadeep.openshop.exception.InvalidRefreshTokenException;
import com.suryadeep.openshop.exception.ResourceNotFoundException;
import com.suryadeep.openshop.repository.RefreshTokenRepository;
import com.suryadeep.openshop.repository.UserRepository;
import com.suryadeep.openshop.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Value("${security.jwt.refresh-expiration-time:604800000}")
    private long refreshExpirationTime = 604800000L;

    @Override
    @Transactional
    public String createRefreshToken(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String rawToken = generateRawToken();
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(sha256(rawToken));
        token.setExpiresAt(Instant.now().plusMillis(refreshExpirationTime));
        token.setRevoked(false);
        refreshTokenRepository.save(token);
        return rawToken;
    }

    @Override
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RefreshTokenRotation rotateRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidRefreshTokenException("Invalid or expired refresh token");
        }
        String hash = sha256(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new InvalidRefreshTokenException("Invalid or expired refresh token"));

        if (existing.isRevoked()) {
            // Reuse of a rotated token may indicate theft: revoke all active tokens for the user.
            revokeAllForUser(existing.getUser().getId());
            throw new InvalidRefreshTokenException("Invalid or expired refresh token");
        }
        if (existing.getExpiresAt() == null || !existing.getExpiresAt().isAfter(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new InvalidRefreshTokenException("Invalid or expired refresh token");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        String newRawToken = generateRawToken();
        RefreshToken replacement = new RefreshToken();
        replacement.setUser(existing.getUser());
        replacement.setTokenHash(sha256(newRawToken));
        replacement.setExpiresAt(Instant.now().plusMillis(refreshExpirationTime));
        replacement.setRevoked(false);
        refreshTokenRepository.save(replacement);

        log.debug("Rotated refresh token for user ID: {}", existing.getUser().getId());
        return new RefreshTokenRotation(existing.getUser(), newRawToken);
    }

    @Override
    @Transactional
    public void revokeRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(sha256(rawRefreshToken)).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            }
        });
    }

    private void revokeAllForUser(Long userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findAllByUserId(userId);
        for (RefreshToken token : tokens) {
            if (!token.isRevoked()) {
                token.setRevoked(true);
            }
        }
        refreshTokenRepository.saveAll(tokens);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
