package com.aegis.auth.api;

import java.time.Instant;

public final class AuthResponses {
    private AuthResponses() { }

    public record UserView(Long id, String username, String role, Instant createdAt) { }
    public record Token(String accessToken, String tokenType, long expiresInSeconds, UserView user) { }
}
