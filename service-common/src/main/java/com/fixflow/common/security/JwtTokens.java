package com.fixflow.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

public final class JwtTokens {
    private JwtTokens() {}
    private static javax.crypto.SecretKey key(String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalArgumentException("FIXFLOW_JWT_SECRET must contain at least 32 UTF-8 bytes");
        return Keys.hmacShaKeyFor(bytes);
    }
    public static String issue(String secret, long accountId, String role, String name, long seconds) {
        Instant now = Instant.now();
        return Jwts.builder().setSubject(Long.toString(accountId)).addClaims(Map.of("role", role, "name", name))
            .setIssuedAt(Date.from(now)).setExpiration(Date.from(now.plusSeconds(seconds)))
            .signWith(key(secret), SignatureAlgorithm.HS256).compact();
    }
    public static Claims verify(String secret, String token) {
        return Jwts.parserBuilder().setSigningKey(key(secret)).build().parseClaimsJws(token).getBody();
    }
}
