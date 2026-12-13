package com.shipmentplatform.yourapp.security;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.common.web.UnauthorizedException;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TOKEN_TYPE = "tokenType";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final AppProperties appProperties;
    private final SecretKey signingKey;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
        byte[] keyBytes = Decoders.BASE64.decode(appProperties.getJwt().getSecret());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user) {
        return buildToken(user, TYPE_ACCESS, appProperties.getJwt().getAccessExpirationMs());
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, TYPE_REFRESH, appProperties.getJwt().getRefreshExpirationMs());
    }

    public long getAccessExpirationSeconds() {
        return appProperties.getJwt().getAccessExpirationMs() / 1000L;
    }

    public AuthenticatedUser parseAndValidateAccessToken(String token) {
        Claims claims = parseClaims(token, TYPE_ACCESS);
        String userId = claims.getSubject();
        String email = claims.get(CLAIM_EMAIL, String.class);
        Role role = Role.valueOf(claims.get(CLAIM_ROLE, String.class));
        return new AuthenticatedUser(userId, email, role);
    }

    public String parseAndValidateRefreshTokenUserId(String token) {
        Claims claims = parseClaims(token, TYPE_REFRESH);
        return claims.getSubject();
    }

    private String buildToken(User user, String tokenType, long expirationMs) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(user.getUserId())
                .issuer(appProperties.getJwt().getIssuer())
                .audience().add(appProperties.getJwt().getAudience()).and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim(CLAIM_EMAIL, user.getEmail())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_TOKEN_TYPE, tokenType)
                .signWith(signingKey)
                .compact();
    }

    private Claims parseClaims(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(appProperties.getJwt().getIssuer())
                    .requireAudience(appProperties.getJwt().getAudience())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String tokenType = claims.get(CLAIM_TOKEN_TYPE, String.class);
            if (!expectedType.equals(tokenType)) {
                throw new UnauthorizedException("Invalid token type");
            }
            return claims;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("Invalid or expired token");
        }
    }
}
