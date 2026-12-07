package com.ninjarpg.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** JWT: acesso 2h, refresh 7 dias (rotativo: cada refresh emite um novo par). */
@Component
public class JwtService {
    private final SecretKey key;
    private static final long ACCESS_MS = 2 * 60 * 60 * 1000L;
    private static final long REFRESH_MS = 7 * 24 * 60 * 60 * 1000L;

    public JwtService(@Value("${app.jwt.secret:troque-este-segredo-em-producao-com-ao-menos-32-caracteres!!}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccess(Long userId, String username) {
        return Jwts.builder().subject(String.valueOf(userId)).claim("username", username)
                .claim("type", "access").issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ACCESS_MS)).signWith(key).compact();
    }

    public String generateRefresh(Long userId) {
        return Jwts.builder().subject(String.valueOf(userId)).claim("type", "refresh").issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + REFRESH_MS)).signWith(key).compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public boolean isAccess(String token) {
        try { return "access".equals(parse(token).get("type")); } catch (Exception e) { return false; }
    }
}
