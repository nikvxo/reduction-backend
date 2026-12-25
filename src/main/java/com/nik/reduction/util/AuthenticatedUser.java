package com.nik.reduction.util;

import org.springframework.security.oauth2.jwt.Jwt;

public final class AuthenticatedUser {
    private AuthenticatedUser() {
    }

    public static Long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
