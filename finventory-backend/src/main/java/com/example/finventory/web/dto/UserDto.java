package com.example.finventory.web.dto;

import com.example.finventory.domain.User;

/** Read-only JSON shape for a {@link User} - deliberately never includes the password hash. */
public record UserDto(Long id, String username, String role, boolean enabled) {
    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getUsername(), user.getRole().name(), user.isEnabled());
    }
}
