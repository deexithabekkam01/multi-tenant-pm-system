package com.saas.pm.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Stateless HS256 JWT utilities, implemented without external JWT libraries.
 * Token payload (base64url JSON): { sub: userId, email, roles: [...], iat, exp }.
 */
@Component
public class JwtUtil {

    public record JwtPayload(UUID userId, String email, List<String> roles) {
    }

    private final Key key;
    private final long expirationMs;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration:86400000}") long expirationMs) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.expirationMs = expirationMs;
    }

    public String generateToken(UUID userId, String email, Collection<String> roles) {
        long now = System.currentTimeMillis();
        String rolesJson = "[" + (roles == null ? "" :
                roles.stream().map(r -> "\"" + escapeJson(r) + "\"")
                        .collect(java.util.stream.Collectors.joining(","))) + "]";
        String claimsJson = "{\"sub\":\"" + userId + "\",\"email\":\"" + escapeJson(email)
                + "\",\"roles\":" + rolesJson + ",\"iat\":" + now + ",\"exp\":" + (now + expirationMs) + "}";
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = base64Url(claimsJson.getBytes(StandardCharsets.UTF_8));
        String signature = base64Url(hmac(header + "." + payload));
        return header + "." + payload + "." + signature;
    }

    public JwtPayload parse(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new InvalidJwtTokenException("Token must have three segments");
        }
        String signingInput = parts[0] + "." + parts[1];
        if (!MessageDigest.isEqual(hmac(signingInput), base64UrlDecode(parts[2]))) {
            throw new InvalidJwtTokenException("Invalid token signature");
        }
        String json = base64UrlDecodeString(parts[1]);
        String userId = extractStringClaim(json, "sub");
        String email = extractStringClaim(json, "email");
        long exp = Long.parseLong(extractStringClaim(json, "exp"));
        if (System.currentTimeMillis() > exp) {
            throw new InvalidJwtTokenException("Token expired");
        }
        List<String> roles = extractRolesClaim(json);
        return new JwtPayload(UUID.fromString(userId), email, roles);
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private byte[] base64UrlDecode(String s) {
        String padded = s;
        while (padded.length() % 4 != 0) {
            padded += "=";
        }
        return Base64.getUrlDecoder().decode(padded);
    }

    private String base64UrlDecodeString(String s) {
        return new String(base64UrlDecode(s), StandardCharsets.UTF_8);
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC failed", e);
        }
    }

    private static String extractStringClaim(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) {
            throw new InvalidJwtTokenException("Missing claim: " + key);
        }
        int colon = json.indexOf(':', i + key.length() + 2);
        int start = skipSpaces(json, colon + 1);
        char first = json.charAt(start);
        if (first == '"') {
            int end = json.indexOf('"', start + 1);
            if (end < 0) {
                throw new InvalidJwtTokenException("Malformed claim: " + key);
            }
            return json.substring(start + 1, end);
        }
        int end = start;
        while (end < json.length() && !Character.isWhitespace(json.charAt(end))
                && json.charAt(end) != ',' && json.charAt(end) != '}') {
            end++;
        }
        return json.substring(start, end);
    }

    private static List<String> extractRolesClaim(String json) {
        int i = json.indexOf("\"roles\"");
        if (i < 0) {
            return List.of();
        }
        int colon = json.indexOf(':', i);
        int start = skipSpaces(json, colon + 1);
        if (json.charAt(start) != '[') {
            return List.of();
        }
        int end = json.indexOf(']', start);
        if (end < 0) {
            throw new InvalidJwtTokenException("Malformed roles claim");
        }
        String inner = json.substring(start + 1, end).trim();
        if (inner.isEmpty()) {
            return List.of();
        }
        List<String> roles = new ArrayList<>();
        for (String part : inner.split(",")) {
            String role = part.trim();
            if (role.startsWith("\"") && role.endsWith("\"")) {
                role = role.substring(1, role.length() - 1);
            }
            roles.add(role);
        }
        return roles;
    }

    private static int skipSpaces(String json, int pos) {
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
