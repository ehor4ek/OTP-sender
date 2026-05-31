package com.otpservice.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.otpservice.util.JwtUtil;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public abstract class BaseHandler {
    protected static final ObjectMapper mapper = new ObjectMapper();
    private static final Logger logger = LoggerFactory.getLogger(BaseHandler.class);

    protected void sendResponse(HttpExchange exchange, int status, Object body) throws IOException {
        String json = mapper.writeValueAsString(body);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
        logger.info("Response: method={} path={} status={}",
                exchange.getRequestMethod(), exchange.getRequestURI().getPath(), status);
    }

    protected void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendResponse(exchange, status, Map.of("error", message));
    }

    protected <T> T parseBody(HttpExchange exchange, Class<T> clazz) throws IOException {
        byte[] body = exchange.getRequestBody().readAllBytes();
        return mapper.readValue(body, clazz);
    }

    protected String extractToken(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        return null;
    }

    protected boolean isAuthenticated(HttpExchange exchange) {
        String token = extractToken(exchange);
        return token != null && JwtUtil.isValid(token);
    }

    protected boolean isAdmin(HttpExchange exchange) {
        String token = extractToken(exchange);
        if (token == null || !JwtUtil.isValid(token)) return false;
        return "ADMIN".equals(JwtUtil.getRole(token));
    }

    protected Long getUserId(HttpExchange exchange) {
        String token = extractToken(exchange);
        if (token == null) return null;
        return JwtUtil.getUserId(token);
    }

    protected void logRequest(HttpExchange exchange) {
        logger.info("Request: method={} path={} remoteAddr={}",
                exchange.getRequestMethod(),
                exchange.getRequestURI().getPath(),
                exchange.getRemoteAddress());
    }
}
