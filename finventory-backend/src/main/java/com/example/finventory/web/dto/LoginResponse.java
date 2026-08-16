package com.example.finventory.web.dto;

/** JSON response body for a successful {@code POST /api/auth/login}. */
public record LoginResponse(String token, Long userId, String username, String role) {
}
