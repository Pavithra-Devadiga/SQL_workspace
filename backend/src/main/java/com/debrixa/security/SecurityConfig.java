package com.debrixa.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                // Stateless API authenticating solely via HttpOnly SameSite JWT cookie
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"status\":401,\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication required.\"}");
                        })
                        .accessDeniedHandler((req, res, e) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"status\":403,\"code\":\"FORBIDDEN\",\"message\":\"Access denied.\"}");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Authenticated profile management endpoints
                        .requestMatchers("/api/auth/profile", "/api/auth/password").authenticated()
                        // Public authentication endpoints
                        .requestMatchers("/api/auth/**").permitAll()
                        // Public non-sensitive platform counts for landing page
                        .requestMatchers(HttpMethod.GET, "/api/public/stats").permitAll()
                        // Practice content, guides, assessments, and grading require sign-in
                        .requestMatchers(HttpMethod.GET,
                                "/api/topics",
                                "/api/datasets",
                                "/api/datasets/*",
                                "/api/questions",
                                "/api/questions/*",
                                "/api/questions/*/cases",
                                "/api/questions/*/hint",
                                "/api/questions/*/solution",
                                "/api/guides",
                                "/api/guides/*",
                                "/api/test-presets"
                        ).authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/grading/evaluate", "/api/grading/evaluate-test").authenticated()
                        // Authenticated user progress, preferences, active test, attempts
                        .requestMatchers("/api/progress/**", "/api/preferences/**", "/api/active-test/**", "/api/attempts/**").authenticated()
                        // Admin-only management API (strictly enforced server-side)
                        .requestMatchers("/api/manage/**").hasRole("ADMIN")
                        .anyRequest().denyAll()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
