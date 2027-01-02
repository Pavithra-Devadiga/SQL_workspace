package com.debrixa.service;

import com.debrixa.config.AppProperties;
import com.debrixa.dto.AuthDtos;
import com.debrixa.entity.PasswordResetToken;
import com.debrixa.entity.Role;
import com.debrixa.entity.User;
import com.debrixa.exception.ApiException;
import com.debrixa.exception.BadRequestException;
import com.debrixa.exception.ConflictException;
import com.debrixa.repository.PasswordResetTokenRepository;
import com.debrixa.repository.UserRepository;
import com.debrixa.security.JwtService;
import com.debrixa.security.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties props;
    private final ObjectMapper objectMapper;
    private final JavaMailSender mailSender;
    private final String smtpHost;
    private final HttpClient httpClient;

    public AuthService(
            UserRepository userRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AppProperties props,
            ObjectMapper objectMapper,
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String smtpHost
    ) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.props = props;
        this.objectMapper = objectMapper;
        this.mailSender = mailSender;
        this.smtpHost = smtpHost != null ? smtpHost.trim() : "";
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    public AuthDtos.AuthConfigResponse getAuthConfig() {
        String googleClientId = trim(props.getAuth().getGoogleClientId());
        boolean googleEnabled = !googleClientId.isEmpty();
        return new AuthDtos.AuthConfigResponse(googleEnabled, googleEnabled ? googleClientId : null, isMailConfigured());
    }

    @Transactional
    public AuthResult register(AuthDtos.RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (req.password().isBlank() || req.password().trim().length() < 8) {
            throw new BadRequestException("Password must be at least 8 non-space characters.");
        }
        String reservedAdminEmail = trim(props.getAdmin().getEmail()).toLowerCase();
        if ((!reservedAdminEmail.isEmpty() && reservedAdminEmail.equals(email))
                || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setAuthProvider("LOCAL");
        user.setRole(Role.USER);
        user = userRepository.save(user);

        return new AuthResult(toResponse(user), buildSessionCookie(jwtService.generateToken(user)));
    }

    public AuthResult login(AuthDtos.LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User existing = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));
        if (existing.getPasswordHash() == null || existing.getPasswordHash().isBlank()) {
            throw new BadRequestException("No password is set for this account yet. Use Google Sign-In or Forgot password to create one.");
        }
        if (!passwordEncoder.matches(req.password(), existing.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }
        return new AuthResult(toResponse(existing), buildSessionCookie(jwtService.generateToken(existing)));
    }

    @Transactional
    public AuthResult loginWithGoogle(AuthDtos.GoogleLoginRequest req) {
        String clientId = trim(props.getAuth().getGoogleClientId());
        if (clientId.isEmpty()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_NOT_CONFIGURED",
                    "Google Sign-In is not configured on the server yet. Set GOOGLE_CLIENT_ID to enable it.");
        }

        try {
            String encoded = URLEncoder.encode(req.idToken().trim(), StandardCharsets.UTF_8);
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + encoded))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> httpRes = httpClient.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (httpRes.statusCode() != 200) {
                throw new BadCredentialsException("Invalid Google sign-in token.");
            }
            JsonNode node = objectMapper.readTree(httpRes.body());
            String aud = node.path("aud").asText("");
            String iss = node.path("iss").asText("");
            boolean emailVerified = "true".equalsIgnoreCase(node.path("email_verified").asText("false"));
            String sub = node.path("sub").asText("");
            String email = node.path("email").asText("").trim().toLowerCase();
            String name = node.path("name").asText("").trim();

            if (!clientId.equals(aud) || sub.isEmpty() || email.isEmpty() || !emailVerified) {
                throw new BadCredentialsException("Google token verification failed.");
            }
            if (!"https://accounts.google.com".equals(iss) && !"accounts.google.com".equals(iss)) {
                throw new BadCredentialsException("Invalid Google token issuer.");
            }

            Optional<User> bySub = userRepository.findByGoogleSub(sub);
            User user;
            if (bySub.isPresent()) {
                user = bySub.get();
                if (user.getRole() == Role.ADMIN) {
                    throw new ConflictException("An account with this email already exists. Please sign in with your email and password.");
                }
            } else {
                String reservedAdminEmail = trim(props.getAdmin().getEmail()).toLowerCase();
                if (!reservedAdminEmail.isEmpty() && reservedAdminEmail.equals(email)) {
                    throw new ConflictException("An account with this email already exists. Please sign in with your email and password.");
                }
                Optional<User> byEmail = userRepository.findByEmailIgnoreCase(email);
                if (byEmail.isPresent()) {
                    // Never auto-link OAuth logins into existing password or privileged accounts
                    throw new ConflictException("An account with this email already exists. Please sign in with your email and password.");
                }
                user = new User();
                user.setName(!name.isEmpty() ? name : email.split("@")[0]);
                user.setEmail(email);
                user.setGoogleSub(sub);
                user.setAuthProvider("GOOGLE");
                user.setRole(Role.USER);
                user = userRepository.save(user);
            }
            return new AuthResult(toResponse(user), buildSessionCookie(jwtService.generateToken(user)));
        } catch (ApiException | BadCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Google token verification error", ex);
            throw new BadCredentialsException("Could not verify Google Sign-In token.");
        }
    }

    @Transactional
    public AuthDtos.ForgotPasswordResponse requestPasswordReset(AuthDtos.ForgotPasswordRequest req, UserPrincipal principal) {
        if (!isMailConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "RESET_NOT_CONFIGURED",
                    "Email delivery is not configured yet. Configure BREVO_API_KEY + MAIL_FROM (or SMTP settings) on the server.");
        }

        String email = req.email().trim().toLowerCase();
        if (principal != null && (principal.getEmail() == null || !principal.getEmail().equalsIgnoreCase(email))) {
            throw new BadRequestException("Please verify using your own signed-in email address.");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("No account found for this email. Please sign up first."));

        boolean hasPassword = user.getPasswordHash() != null && !user.getPasswordHash().isBlank();
        if (!hasPassword && (principal == null || !principal.getId().equals(user.getId()))) {
            throw new BadRequestException("No password is saved for this account yet. Sign in with Google first, then verify your email in Profile Settings to set a password.");
        }

        resetTokenRepository.markAllUnusedAsUsed(user.getId(), Instant.now());
        String otpCode = String.valueOf(100000 + RANDOM.nextInt(900000));

        byte[] rawBytes = new byte[32];
        RANDOM.nextBytes(rawBytes);
        String rawLinkToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(user);
        entity.setTokenHash(sha256Hex(rawLinkToken));
        entity.setCodeHash(sha256Hex(user.getId() + ":" + otpCode));
        entity.setExpiresAt(Instant.now().plus(Duration.ofMinutes(Math.max(5, props.getAuth().getResetTokenMinutes()))));
        resetTokenRepository.save(entity);

        String baseUrl = trim(props.getAuth().getFrontendUrl());
        String sep = baseUrl.contains("?") ? "&" : "?";
        String resetLink = baseUrl + sep + "resetToken=" + URLEncoder.encode(rawLinkToken, StandardCharsets.UTF_8);

        String subject = "Your Debrixa verification code: " + otpCode;
        String html = """
                <div style="font-family:Inter,Arial,sans-serif;max-width:520px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:16px;background:#ffffff;color:#0f172a;">
                  <h2 style="margin:0 0 8px;color:#4f46e5;">Debrixa</h2>
                  <p style="margin:0 0 16px;font-size:14px;">Hello %s,</p>
                  <p style="margin:0 0 12px;font-size:14px;">Use this 6-digit verification code to reset or set your password:</p>
                  <div style="margin:16px 0;padding:16px;border-radius:12px;background:#eef2ff;text-align:center;font-size:28px;font-weight:800;letter-spacing:8px;color:#312e81;">%s</div>
                  <p style="margin:16px 0 8px;font-size:13px;color:#475569;">Or open this link directly:</p>
                  <p style="margin:0 0 16px;word-break:break-all;"><a href="%s" style="color:#4f46e5;font-weight:600;">Reset Password</a></p>
                  <p style="margin:0;font-size:12px;color:#64748b;">This code expires in %d minutes. If you did not request this, you can safely ignore this email.</p>
                </div>
                """.formatted(escapeHtml(user.getName()), otpCode, resetLink, props.getAuth().getResetTokenMinutes());

        try {
            if (isBrevoConfigured()) {
                sendViaBrevo(user.getEmail(), user.getName(), subject, html);
            } else {
                sendViaSmtp(user.getEmail(), subject, html);
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Password reset email delivery failed", ex);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "MAIL_FAILED", "Could not send verification email right now.");
        }

        return new AuthDtos.ForgotPasswordResponse(
                true,
                "A 6-digit verification code has been sent to your email."
        );
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest req, UserPrincipal principal) {
        if (req.newPassword().isBlank() || req.newPassword().trim().length() < 8) {
            throw new BadRequestException("Password must be at least 8 non-space characters.");
        }
        String hash = sha256Hex(req.token().trim());
        PasswordResetToken token = resetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link."));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This password reset link has expired or was already used.");
        }
        User user = token.getUser();
        boolean hasPassword = user.getPasswordHash() != null && !user.getPasswordHash().isBlank();
        if (!hasPassword && (principal == null || !principal.getId().equals(user.getId()))) {
            throw new BadRequestException("No password is saved for this account yet. Sign in with Google first, then verify your email in Profile Settings to set a password.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);

        resetTokenRepository.markAllUnusedAsUsed(user.getId(), Instant.now());
    }

    @Transactional
    public AuthResult resetPasswordWithOtp(AuthDtos.ResetPasswordOtpRequest req, UserPrincipal principal) {
        if (req.newPassword().isBlank() || req.newPassword().trim().length() < 8) {
            throw new BadRequestException("Password must be at least 8 non-space characters.");
        }
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("No account found for this email. Please sign up first."));
        boolean hasPassword = user.getPasswordHash() != null && !user.getPasswordHash().isBlank();
        if (!hasPassword && (principal == null || !principal.getId().equals(user.getId()))) {
            throw new BadRequestException("No password is saved for this account yet. Sign in with Google first, then verify your email in Profile Settings to set a password.");
        }
        PasswordResetToken token = resetTokenRepository.findFirstByUserIdAndCodeHashIsNotNullOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new BadRequestException("No verification code found. Request a new code."));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This verification code has expired. Request a new code.");
        }
        if (token.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new BadRequestException("Too many incorrect attempts. Request a new code.");
        }
        String expected = token.getCodeHash();
        String actual = sha256Hex(user.getId() + ":" + req.code().trim());
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8))) {
            token.setAttempts(token.getAttempts() + 1);
            resetTokenRepository.save(token);
            throw new BadCredentialsException("Incorrect verification code.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user = userRepository.save(user);

        resetTokenRepository.markAllUnusedAsUsed(user.getId(), Instant.now());
        return new AuthResult(toResponse(user), buildSessionCookie(jwtService.generateToken(user)));
    }

    @Transactional
    public AuthDtos.UserResponse updateProfile(Long userId, AuthDtos.UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found."));
        user.setName(req.name().trim());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public AuthDtos.UserResponse changePassword(Long userId, AuthDtos.ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found."));
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new BadRequestException("Verify your account via email OTP first to set a password.");
        }
        if (req.currentPassword() == null || req.currentPassword().isBlank()
                || !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect.");
        }
        if (req.newPassword().isBlank() || req.newPassword().trim().length() < 8) {
            throw new BadRequestException("Password must be at least 8 non-space characters.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user = userRepository.save(user);
        resetTokenRepository.markAllUnusedAsUsed(user.getId(), Instant.now());
        return toResponse(user);
    }

    public ResponseCookie clearCookie() {
        return ResponseCookie.from(props.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(props.getJwt().isCookieSecure())
                .sameSite(props.getJwt().getCookieSameSite())
                .path("/")
                .maxAge(0)
                .build();
    }

    public AuthDtos.UserResponse toResponse(User user) {
        return new AuthDtos.UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAuthProvider(),
                user.getPasswordHash() != null && !user.getPasswordHash().isBlank(),
                user.getThemePreference(),
                user.getRole() == Role.ADMIN
        );
    }

    public AuthDtos.UserResponse toResponse(UserPrincipal principal) {
        return new AuthDtos.UserResponse(
                principal.getId(),
                principal.getName(),
                principal.getEmail(),
                principal.getAuthProvider(),
                principal.isHasPassword(),
                principal.getThemePreference(),
                principal.getRole() == Role.ADMIN
        );
    }

    @Transactional
    public void updateTheme(Long userId, String theme) {
        if (!"light".equals(theme) && !"dark".equals(theme)) {
            throw new BadRequestException("Theme must be 'light' or 'dark'.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found."));
        user.setThemePreference(theme);
        userRepository.save(user);
    }

    private boolean isBrevoConfigured() {
        return !trim(props.getAuth().getBrevoApiKey()).isEmpty() && !trim(props.getAuth().getMailFrom()).isEmpty();
    }

    private boolean isSmtpConfigured() {
        return mailSender != null && !smtpHost.isEmpty() && !trim(props.getAuth().getMailFrom()).isEmpty();
    }

    private boolean isMailConfigured() {
        return isBrevoConfigured() || isSmtpConfigured();
    }

    private void sendViaBrevo(String toEmail, String toName, String subject, String htmlContent) throws Exception {
        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", "Debrixa", "email", trim(props.getAuth().getMailFrom())),
                "to", List.of(Map.of("email", toEmail, "name", toName != null && !toName.isBlank() ? toName : toEmail)),
                "subject", subject,
                "htmlContent", htmlContent
        );
        String json = objectMapper.writeValueAsString(payload);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(12))
                .header("api-key", trim(props.getAuth().getBrevoApiKey()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            log.warn("Brevo API email failed with status {}", res.statusCode());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "MAIL_FAILED", "Could not send verification email right now.");
        }
    }

    private void sendViaSmtp(String toEmail, String subject, String htmlContent) throws Exception {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");
        helper.setFrom(new InternetAddress(trim(props.getAuth().getMailFrom()), "Debrixa", "UTF-8"));
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        mailSender.send(mimeMessage);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String trim(String s) {
        return s != null ? s.trim() : "";
    }

    private ResponseCookie buildSessionCookie(String token) {
        return ResponseCookie.from(props.getJwt().getCookieName(), token)
                .httpOnly(true)
                .secure(props.getJwt().isCookieSecure())
                .sameSite(props.getJwt().getCookieSameSite())
                .path("/")
                .maxAge(jwtService.getExpirationSeconds())
                .build();
    }

    public record AuthResult(AuthDtos.UserResponse user, ResponseCookie cookie) {}
}
