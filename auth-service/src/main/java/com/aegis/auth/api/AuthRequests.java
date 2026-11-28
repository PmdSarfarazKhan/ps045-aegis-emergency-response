package com.aegis.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() { }

    public record Register(@NotBlank @Size(min = 3, max = 80) String username,
                           @NotBlank @Size(min = 12, max = 128) String password) { }

    public record Login(@NotBlank String username, @NotBlank String password) { }
}
