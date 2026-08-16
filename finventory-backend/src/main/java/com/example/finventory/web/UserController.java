package com.example.finventory.web;

import com.example.finventory.domain.Role;
import com.example.finventory.domain.User;
import com.example.finventory.service.CurrentUserService;
import com.example.finventory.service.UserManagementService;
import com.example.finventory.web.dto.ChangePasswordRequest;
import com.example.finventory.web.dto.CreateUserRequest;
import com.example.finventory.web.dto.SetUserStatusRequest;
import com.example.finventory.web.dto.UserDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * UserController
 *
 * <p><b>Responsibility:</b> the REST surface for user account
 * management. Most endpoints here are {@code SUPER_ADMIN}-only (listing
 * accounts, creating new ones, enabling/disabling logins - matching
 * {@link Role}'s Javadoc: this is the one capability that does not
 * extend down to plain {@code ADMIN}). {@code PUT /api/users/me/password}
 * is the one deliberate exception - open to every authenticated role,
 * since anyone should be able to change their own password without
 * needing SUPER_ADMIN involvement. Each mutating endpoint carries its
 * own {@code @PreAuthorize} rather than one class-level annotation, so
 * that exception is expressed explicitly rather than needing a
 * workaround.</p>
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserManagementService userManagementService;
    private final CurrentUserService currentUserService;

    public UserController(UserManagementService userManagementService, CurrentUserService currentUserService) {
        this.userManagementService = userManagementService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<UserDto> list() {
        return userManagementService.findAll().stream().map(UserDto::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserDto> create(@Valid @RequestBody CreateUserRequest request) {
        User user = userManagementService.createUser(request.username(), request.password(), Role.valueOf(request.role()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDto.from(user));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public UserDto setStatus(@PathVariable Long id, @Valid @RequestBody SetUserStatusRequest request) {
        User user = userManagementService.setEnabled(id, request.enabled());
        return UserDto.from(user);
    }

    @PutMapping("/me/password")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> changeOwnPassword(@Valid @RequestBody ChangePasswordRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        userManagementService.changeOwnPassword(currentUser, request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
