package com.suryadeep.openshop.service;

import com.suryadeep.openshop.entity.User;

public interface RefreshTokenService {

    String createRefreshToken(String email);

    RefreshTokenRotation rotateRefreshToken(String rawRefreshToken);

    void revokeRefreshToken(String rawRefreshToken);

    record RefreshTokenRotation(User user, String refreshToken) {
    }
}
