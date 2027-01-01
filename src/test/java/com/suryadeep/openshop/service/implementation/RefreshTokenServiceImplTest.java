package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.entity.RefreshToken;
import com.suryadeep.openshop.entity.User;
import com.suryadeep.openshop.exception.InvalidRefreshTokenException;
import com.suryadeep.openshop.repository.RefreshTokenRepository;
import com.suryadeep.openshop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    private User user;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(refreshTokenService, "refreshExpirationTime", 60000L);
        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
    }

    @Test
    void testCreateRefreshTokenStoresHashNotRawToken() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        String rawToken = refreshTokenService.createRefreshToken("test@example.com");

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken stored = captor.getValue();
        assertEquals(RefreshTokenServiceImpl.sha256(rawToken), stored.getTokenHash());
        assertNotEquals(rawToken, stored.getTokenHash());
        assertEquals(user, stored.getUser());
        assertFalse(stored.isRevoked());
        assertTrue(stored.getExpiresAt().isAfter(Instant.now()));
    }

    @Test
    void testRotateValidTokenRevokesOldAndIssuesNew() {
        String oldRaw = "old-refresh-token";
        RefreshToken existing = new RefreshToken();
        existing.setId(5L);
        existing.setUser(user);
        existing.setTokenHash(RefreshTokenServiceImpl.sha256(oldRaw));
        existing.setExpiresAt(Instant.now().plusSeconds(60));
        existing.setRevoked(false);

        when(refreshTokenRepository.findByTokenHashForUpdate(RefreshTokenServiceImpl.sha256(oldRaw)))
                .thenReturn(Optional.of(existing));

        RefreshTokenServiceRotationResult result = rotate(oldRaw);

        assertNotNull(result.rotation().refreshToken());
        assertNotEquals(oldRaw, result.rotation().refreshToken());
        assertEquals(user, result.rotation().user());
        assertTrue(existing.isRevoked());
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    private RefreshTokenServiceRotationResult rotate(String raw) {
        var rotation = refreshTokenService.rotateRefreshToken(raw);
        return new RefreshTokenServiceRotationResult(rotation);
    }

    private record RefreshTokenServiceRotationResult(
            com.suryadeep.openshop.service.RefreshTokenService.RefreshTokenRotation rotation) {
    }

    @Test
    void testRotateExpiredTokenIsRejectedAndRevoked() {
        String raw = "expired-token";
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(RefreshTokenServiceImpl.sha256(raw));
        token.setExpiresAt(Instant.now().minusSeconds(5));
        token.setRevoked(false);

        when(refreshTokenRepository.findByTokenHashForUpdate(RefreshTokenServiceImpl.sha256(raw)))
                .thenReturn(Optional.of(token));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken(raw));
        assertTrue(token.isRevoked());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void testRotateRevokedTokenRevokesAllUserTokens() {
        String raw = "reused-token";
        RefreshToken reused = new RefreshToken();
        reused.setUser(user);
        reused.setTokenHash(RefreshTokenServiceImpl.sha256(raw));
        reused.setExpiresAt(Instant.now().plusSeconds(60));
        reused.setRevoked(true);

        RefreshToken active = new RefreshToken();
        active.setUser(user);
        active.setTokenHash("another-hash");
        active.setRevoked(false);
        List<RefreshToken> tokens = new ArrayList<>(List.of(reused, active));

        when(refreshTokenRepository.findByTokenHashForUpdate(RefreshTokenServiceImpl.sha256(raw)))
                .thenReturn(Optional.of(reused));
        when(refreshTokenRepository.findAllByUserId(1L)).thenReturn(tokens);

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken(raw));
        assertTrue(active.isRevoked());
        verify(refreshTokenRepository).saveAll(tokens);
    }

    @Test
    void testRevokeRefreshTokenMarksRevoked() {
        String raw = "logout-token";
        RefreshToken token = new RefreshToken();
        token.setTokenHash(RefreshTokenServiceImpl.sha256(raw));
        token.setRevoked(false);
        when(refreshTokenRepository.findByTokenHash(RefreshTokenServiceImpl.sha256(raw)))
                .thenReturn(Optional.of(token));

        refreshTokenService.revokeRefreshToken(raw);

        assertTrue(token.isRevoked());
        verify(refreshTokenRepository).save(token);
    }
}
