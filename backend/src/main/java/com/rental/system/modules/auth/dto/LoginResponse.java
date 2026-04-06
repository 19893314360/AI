package com.rental.system.modules.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserInfoResponse userInfo) {
}

