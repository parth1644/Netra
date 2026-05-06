package com.visionaid.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Utility for creating and validating JWTs used by Netra's
 * device-based invisible authentication flow.
 *
 * <p>The JWT {@code sub} (subject) claim is set to the device's UUID.
 * No username or password is involved — the device ID is the sole credential.
 */
@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtUtil(
            @Value("${netra.jwt.secret}") String secret,
            @Value("${netra.jwt.expiration-ms}") long expirationMs) {
        // JJWT 0.12: derive HMAC-SHA256 key from the configured secret bytes
        this.secretKey   = Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                java.util.Base64.getEncoder().encodeToString(secret.getBytes())));
        this.expirationMs = expirationMs;
    }

    /**
     * Generates a signed JWT whose subject is the device UUID.
     *
     * @param deviceId the unique device identifier
     * @return compact serialized JWT string
     */
    public String generateToken(String deviceId) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(deviceId)
                .claim("type", "device")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Extracts and validates the device UUID from a JWT.
     *
     * @param token the compact JWT string (without "Bearer " prefix)
     * @return device UUID stored in the {@code sub} claim
     * @throws JwtException if the token is invalid, expired, or tampered
     */
    public String extractDeviceId(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Returns {@code true} when the token signature is valid and not yet expired.
     *
     * @param token the compact JWT string
     * @return {@code true} if valid
     */
    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
