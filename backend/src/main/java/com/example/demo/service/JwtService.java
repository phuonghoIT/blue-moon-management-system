package com.example.demo.service;

import com.example.demo.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final String base64Secret;
    private final long expirationMs;

    public JwtService(
            @Value("${JWT_SECRET:${app.jwt.secret:}}") String base64Secret,
            @Value("${JWT_EXPIRATION_MS:${app.jwt.expiration-ms:3600000}}") long expirationMs) {
        this.base64Secret = base64Secret;
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {
        if (base64Secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured with a Base64-encoded key");
        }
        if (expirationMs <= 0) {
            throw new IllegalStateException("JWT_EXPIRATION_MS must be greater than zero");
        }

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusMillis(expirationMs);
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("username", user.getUsername())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey signingKey() {
        if (base64Secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured with a Base64-encoded key");
        }
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    }

    public long getExpiresInSeconds() {
        return expirationMs / 1000;
    }
}