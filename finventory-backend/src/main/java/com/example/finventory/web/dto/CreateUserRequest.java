package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** JSON request body for {@code POST /api/users} (SUPER_ADMIN only). */
public record CreateUserRequest(
        @NotBlank String username,
        @NotBlank @Size(min = 8, message = "password must be at least 8 characters") String password,
        @NotNull String role // "STAFF" | "ADMIN" | "SUPER_ADMIN"
) {
}
