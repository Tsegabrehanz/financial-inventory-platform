package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotNull;

/** JSON request body for {@code PUT /api/users/{id}/status}. */
public record SetUserStatusRequest(@NotNull Boolean enabled) {
}
