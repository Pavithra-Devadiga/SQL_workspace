package com.debrixa.security;

import com.debrixa.config.AppProperties;
import com.debrixa.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationSeconds;

    public JwtService(AppProperties props) {
        String raw = props.getJwt().getSecret() != null ? props.getJwt().getSecret().trim() : "";
        if (raw.isEmpty()) {
            throw new IllegalStateException("JWT_SECRET environment variable must be set (minimum 32 bytes).");
        }
        byte[] bytes;
        try {
            byte[] decoded = Decoders.BASE64.decode(raw);
            bytes = decoded.length >= 32 ? decoded : raw.getBytes(StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            bytes = raw.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes long for HS256 signing.");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expirationSeconds = props.getJwt().getExpirationSeconds();
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expirationSeconds);
        String subject = user.getEmail() != null ? user.getEmail() : String.valueOf(user.getId());
        return Jwts.builder()
                .subject(subject)
                .claim("uid", user.getId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
