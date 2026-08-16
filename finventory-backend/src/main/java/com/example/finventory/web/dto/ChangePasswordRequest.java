package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** JSON request body for {@code PUT /api/users/me/password} - any authenticated user changing their own password. */
public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, message = "new password must be at least 8 characters") String newPassword
) {
}
