package com.luxeretail.user_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Service
public class JwtService {

    private static final String HEADER = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final String issuer;
    private final Duration expiration;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.issuer}") String issuer,
            @Value("${app.security.jwt.expiration}") String expiration) {
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.issuer = issuer;
        this.expiration = Duration.parse(expiration);
        if (this.secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
        }
        if (this.expiration.isZero() || this.expiration.isNegative()) {
            throw new IllegalStateException("JWT expiration must be positive");
        }
    }

    public String createToken(String email) {
        Instant issuedAt = Instant.now();
        String payload;
        try {
            payload = Base64.getUrlEncoder().withoutPadding().encodeToString(objectMapper.writeValueAsBytes(
                    new TokenClaims(email, issuer, issuedAt.getEpochSecond(), issuedAt.plus(expiration).getEpochSecond())));
        } catch (Exception e) {
            throw new IllegalStateException("Could not create authentication token", e);
        }
        String content = HEADER + "." + payload;
        return content + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sign(content));
    }

    public Optional<String> subject(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !parts[0].equals(HEADER)) {
                return Optional.empty();
            }
            byte[] providedSignature = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), providedSignature)) {
                return Optional.empty();
            }

            JsonNode claims = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            long now = Instant.now().getEpochSecond();
            if (!issuer.equals(claims.path("iss").asText())
                    || !claims.path("sub").isTextual()
                    || !claims.path("exp").canConvertToLong()
                    || claims.path("exp").asLong() <= now
                    || !claims.path("iat").canConvertToLong()
                    || claims.path("iat").asLong() > now + 60) {
                return Optional.empty();
            }
            return Optional.of(claims.path("sub").asText());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public long expiresInSeconds() {
        return expiration.toSeconds();
    }

    private byte[] sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(content.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign authentication token", e);
        }
    }

    private record TokenClaims(String sub, String iss, long iat, long exp) {
    }
}
