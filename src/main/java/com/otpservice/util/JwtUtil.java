package com.otpservice.util;

import com.otpservice.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Properties;

public class JwtUtil {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtil.class);
    private static final Key SECRET_KEY;
    private static final long EXPIRATION_MS;

    static {
        try (InputStream is = JwtUtil.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            Properties props = new Properties();
            props.load(is);
            String secret = props.getProperty("jwt.secret");
            int minutes = Integer.parseInt(props.getProperty("jwt.expiration.minutes", "60"));
            SECRET_KEY = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            EXPIRATION_MS = (long) minutes * 60 * 1000;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load JWT config", e);
        }
    }

    public static String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + EXPIRATION_MS);
        return Jwts.builder()
                .setSubject(user.getLogin())
                .claim("role", user.getRole().name())
                .claim("userId", user.getId())
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(SECRET_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    public static Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(SECRET_KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public static boolean isValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            logger.debug("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    public static String getLogin(String token) {
        return parseToken(token).getSubject();
    }

    public static String getRole(String token) {
        return parseToken(token).get("role", String.class);
    }

    public static Long getUserId(String token) {
        return parseToken(token).get("userId", Long.class);
    }
}
