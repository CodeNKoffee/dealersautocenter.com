package com.dealersauto.inventory.shared.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;

/**
 * Stateless JWT utility.
 *
 * <p>Token payload:</p>
 * <pre>
 *   sub      : username / userId
 *   role     : TENANT_USER | GLOBAL_ADMIN
 *   tenantId : caller's tenant (may be null for GLOBAL_ADMIN)
 * </pre>
 *
 * <p>The secret key is provided via {@code app.jwt.secret} (minimum 256-bit
 * hex string) and injected through Spring's @Value.  In production this
 * value comes from Vault / AWS Secrets Manager via environment variables.</p>
 */
@Slf4j
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long      expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        this.signingKey   = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
    }

    // ---------------------------------------------------------------
    // Generation
    // ---------------------------------------------------------------

    public String generateToken(String subject, Role role, String tenantId) {
        return Jwts.builder()
                .subject(subject)
                .claims(Map.of(
                        "role",     role.name(),
                        "tenantId", tenantId != null ? tenantId : ""
                ))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    // ---------------------------------------------------------------
    // Validation & extraction
    // ---------------------------------------------------------------

    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractSubject(String token) {
        return extractAllClaims(token).getSubject();
    }

    public Role extractRole(String token) {
        String role = extractAllClaims(token).get("role", String.class);
        return Role.valueOf(role);
    }

    public String extractTenantId(String token) {
        String t = extractAllClaims(token).get("tenantId", String.class);
        return (t == null || t.isBlank()) ? null : t;
    }

    public boolean isTokenValid(String token) {
        try {
            extractAllClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
            return false;
        }
    }
}
