package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;

/** JSON request body for {@code POST /api/auth/login}. */
public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}
