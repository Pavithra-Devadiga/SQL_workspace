package com.debrixa.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 72) String password
    ) {}

    public record GoogleLoginRequest(
            @NotBlank String idToken
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email @Size(max = 150) String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record ResetPasswordOtpRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "Enter the 6-digit verification code") String code,
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String name
    ) {}

    public record ChangePasswordRequest(
            @Size(max = 72) String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record AuthConfigResponse(
            boolean googleEnabled,
            String googleClientId,
            boolean passwordResetEmailEnabled
    ) {}

    public record ForgotPasswordResponse(
            boolean ok,
            String message
    ) {}

    public record UserResponse(
            Long id,
            String name,
            String email,
            String authProvider,
            boolean hasPassword,
            String themePreference,
            boolean canManage
    ) {}

    public record ThemePreferenceRequest(
            @NotBlank String theme
    ) {}

    public record PublicStatsResponse(
            long questionCount,
            long topicCount,
            long guideCount,
            long presetCount
    ) {}
}
