package com.debrixa.controller;

import com.debrixa.dto.AuthDtos;
import com.debrixa.security.UserPrincipal;
import com.debrixa.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/config")
    public AuthDtos.AuthConfigResponse config() {
        return authService.getAuthConfig();
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.UserResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        AuthService.AuthResult res = authService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, res.cookie().toString())
                .body(res.user());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.UserResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        AuthService.AuthResult res = authService.login(req);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, res.cookie().toString())
                .body(res.user());
    }

    @PostMapping("/google")
    public ResponseEntity<AuthDtos.UserResponse> googleLogin(@Valid @RequestBody AuthDtos.GoogleLoginRequest req) {
        AuthService.AuthResult res = authService.loginWithGoogle(req);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, res.cookie().toString())
                .body(res.user());
    }

    @PostMapping("/forgot-password")
    public AuthDtos.ForgotPasswordResponse forgotPassword(
            @Valid @RequestBody AuthDtos.ForgotPasswordRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return authService.requestPasswordReset(req, principal);
    }

    @PostMapping("/reset-password")
    public Map<String, Object> resetPassword(
            @Valid @RequestBody AuthDtos.ResetPasswordRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        authService.resetPassword(req, principal);
        return Map.of("ok", true, "message", "Your password has been updated. Please sign in.");
    }

    @PostMapping("/reset-password-otp")
    public ResponseEntity<AuthDtos.UserResponse> resetPasswordOtp(
            @Valid @RequestBody AuthDtos.ResetPasswordOtpRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        AuthService.AuthResult res = authService.resetPasswordWithOtp(req, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, res.cookie().toString())
                .body(res.user());
    }

    @PutMapping("/profile")
    public AuthDtos.UserResponse updateProfile(
            @Valid @RequestBody AuthDtos.UpdateProfileRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return authService.updateProfile(principal.getId(), req);
    }

    @PutMapping("/password")
    public AuthDtos.UserResponse changePassword(
            @Valid @RequestBody AuthDtos.ChangePasswordRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return authService.changePassword(principal.getId(), req);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Boolean>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, authService.clearCookie().toString())
                .body(Map.of("ok", true));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", 401, "code", "UNAUTHORIZED", "message", "Not signed in."));
        }
        return ResponseEntity.ok(authService.toResponse(principal));
    }
}
