package com.suryadeep.openshop.dto.response;

import lombok.Data;

@Data
public class LoginResponse {
    private String tokenType = "Bearer";
    private String accessToken;
    private String refreshToken;

    public LoginResponse(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }
}
