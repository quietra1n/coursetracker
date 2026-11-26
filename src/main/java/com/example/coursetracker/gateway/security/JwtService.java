package com.example.coursetracker.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/** JWT HS256 без внешних библиотек: подпись проверяется на каждом запросе. */
@Component
public class JwtService {
    private final byte[] secret;
    private final Duration ttl;
    private final Clock clock;
    private final ObjectMapper objectMapper;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-token-ttl-minutes:120}") long ttlMinutes,
                      Clock clock, ObjectMapper objectMapper) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    public String generate(String email) {
        try {
            long issued = clock.instant().getEpochSecond();
            String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", email);
            claims.put("iat", issued);
            claims.put("exp", issued + ttl.getSeconds());
            claims.put("role", "USER");
            String payload = encode(objectMapper.writeValueAsString(claims));
            String input = header + "." + payload;
            return input + "." + encode(hmac(input));
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось выпустить JWT", e);
        }
    }

    /** Возвращает subject или null, если подпись неверна/токен просрочен. */
    public String verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String input = parts[0] + "." + parts[1];
            if (!constantEquals(encode(hmac(input)), parts[2])) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> claims = objectMapper.readValue(decode(parts[1]), Map.class);
            Object exp = claims.get("exp");
            if (exp == null || ((Number) exp).longValue() < clock.instant().getEpochSecond()) {
                return null;
            }
            Object sub = claims.get("sub");
            return sub == null ? null : sub.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public long ttlSeconds() {
        return ttl.getSeconds();
    }

    private byte[] hmac(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String encode(String value) {
        return encode(value.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private static boolean constantEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}
