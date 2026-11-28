package com.aegis.auth.security;

import com.aegis.auth.user.AppUser;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtTokenService {
    private final SecretKey signingKey;
    private final long lifetimeSeconds;

    public JwtTokenService(@Value("${security.jwt.secret}") String secret,
                           @Value("${security.jwt.lifetime-seconds:1200}") long lifetimeSeconds) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes.");
        }
        if (lifetimeSeconds <= 0) {
            throw new IllegalArgumentException("JWT_LIFETIME_SECONDS must be greater than zero.");
        }
        this.signingKey = new SecretKeySpec(key, "HmacSHA256");
        this.lifetimeSeconds = lifetimeSeconds;
    }

    public String issue(AppUser user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getUsername())
                .issuer("aegis-auth")
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetimeSeconds, ChronoUnit.SECONDS)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public long getLifetimeSeconds() {
        return lifetimeSeconds;
    }
}
