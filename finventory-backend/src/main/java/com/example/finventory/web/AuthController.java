package com.example.finventory.web;

import com.example.finventory.domain.User;
import com.example.finventory.repository.UserRepository;
import com.example.finventory.security.JwtService;
import com.example.finventory.web.dto.LoginRequest;
import com.example.finventory.web.dto.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthController
 *
 * <p><b>Responsibility:</b> the only endpoint that doesn't require a JWT
 * (see {@code SecurityConfig}). Delegates credential checking entirely to
 * Spring Security's {@link AuthenticationManager} (which in turn uses
 * {@code UserDetailsServiceImpl} + the configured {@code PasswordEncoder}
 * to verify against the stored BCrypt hash), and on success issues a JWT
 * via {@link JwtService}. This class contains no password-verification
 * logic itself.</p>
 *
 * <p>Also resolves and returns the caller's numeric user id (via {@link
 * UserRepository}) - a read-only lookup for the response payload only,
 * not part of authentication itself, so the frontend can compare "is
 * this my own transaction" for approval-button UX without a second
 * round trip. The backend's own segregation-of-duties check in {@code
 * TransactionService} does not rely on this and would reject
 * self-approval regardless of what the frontend shows.</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService, UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException e) {
            throw new BadCredentialsException("Incorrect username or password");
        }

        String role = authentication.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.replace("ROLE_", ""))
                .orElseThrow(() -> new IllegalStateException("Authenticated user has no role"));

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated username has no matching User row"));

        String token = jwtService.generateToken(authentication.getName(), role);
        return new LoginResponse(token, user.getId(), authentication.getName(), role);
    }
}
