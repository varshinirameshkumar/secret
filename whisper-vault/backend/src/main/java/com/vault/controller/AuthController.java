package com.vault.controller;

import com.vault.dto.*;
import com.vault.model.ActivityLog;
import com.vault.model.User;
import com.vault.repository.UserRepository;
import com.vault.security.TokenProvider;
import com.vault.service.ActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login, and profile management")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authManager;
    private final TokenProvider tokenProvider;
    private final ActivityService activityService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request,
                                                               HttpServletRequest httpRequest) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("Username already taken"));
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("Email already registered"));
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(request.getDisplayName() != null ? request.getDisplayName() : request.getUsername());
        userRepository.save(user);

        activityService.log(user.getUsername(), null, null,
                ActivityLog.ActivityType.USER_REGISTERED, httpRequest.getRemoteAddr());

        String token = tokenProvider.generateToken(user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created successfully", new AuthResponse(token, toDto(user))));
    }

    @PostMapping("/login")
    @Operation(summary = "Login and receive JWT")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                            HttpServletRequest httpRequest) {
        try {
            Authentication auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

            User user = userRepository.findByUsername(request.getUsername()).orElseThrow();
            user.setLastLoginAt(Instant.now());
            userRepository.save(user);

            activityService.log(user.getUsername(), null, null,
                    ActivityLog.ActivityType.USER_LOGIN, httpRequest.getRemoteAddr());

            String token = tokenProvider.generateToken(user.getUsername());
            return ResponseEntity.ok(ApiResponse.ok(new AuthResponse(token, toDto(user))));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid credentials"));
        }
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<ApiResponse<UserDTO>> me(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        return ResponseEntity.ok(ApiResponse.ok(toDto(user)));
    }

    @PutMapping("/me/notifications")
    @Operation(summary = "Toggle email notifications")
    public ResponseEntity<ApiResponse<UserDTO>> toggleNotifications(@RequestParam boolean enabled,
                                                                      Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        user.setEmailNotificationsEnabled(enabled);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("Notifications updated", toDto(user)));
    }

    private UserDTO toDto(User user) {
        return new UserDTO(user.getId(), user.getUsername(), user.getEmail(),
                user.getDisplayName(), user.isEmailNotificationsEnabled(),
                user.getCreatedAt(), user.getLastLoginAt());
    }
}
