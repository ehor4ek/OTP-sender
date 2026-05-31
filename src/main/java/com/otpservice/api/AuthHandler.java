package com.otpservice.api;

import com.otpservice.model.User;
import com.otpservice.service.AuthService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class AuthHandler extends BaseHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(AuthHandler.class);
    private final AuthService authService = new AuthService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        logRequest(exchange);
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if ("POST".equals(method) && path.endsWith("/register")) {
                handleRegister(exchange);
            } else if ("POST".equals(method) && path.endsWith("/login")) {
                handleLogin(exchange);
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            logger.error("Auth handler error: {}", e.getMessage());
            sendError(exchange, 500, "Internal server error");
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        Map body = parseBody(exchange, Map.class);
        String login = (String) body.get("login");
        String password = (String) body.get("password");
        String roleStr = (String) body.getOrDefault("role", "USER");

        if (login == null || password == null) {
            sendError(exchange, 400, "login and password are required");
            return;
        }

        User.Role role;
        try {
            role = User.Role.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, "Invalid role. Use USER or ADMIN.");
            return;
        }

        try {
            User user = authService.register(login, password, role);
            logger.info("Registration successful: login={}, role={}", login, role);
            sendResponse(exchange, 201, Map.of(
                    "id", user.getId(),
                    "login", user.getLogin(),
                    "role", user.getRole().name()
            ));
        } catch (IllegalArgumentException e) {
            sendError(exchange, 409, e.getMessage());
        }
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Map body = parseBody(exchange, Map.class);
        String login = (String) body.get("login");
        String password = (String) body.get("password");

        if (login == null || password == null) {
            sendError(exchange, 400, "login and password are required");
            return;
        }

        try {
            String token = authService.login(login, password);
            logger.info("Login successful: login={}", login);
            sendResponse(exchange, 200, Map.of("token", token));
        } catch (IllegalArgumentException e) {
            sendError(exchange, 401, e.getMessage());
        }
    }
}
