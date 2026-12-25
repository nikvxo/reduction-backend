package com.nik.reduction.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, String email) {
}
