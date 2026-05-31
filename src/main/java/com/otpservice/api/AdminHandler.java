package com.otpservice.api;

import com.otpservice.model.OtpConfig;
import com.otpservice.model.User;
import com.otpservice.service.AdminService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AdminHandler extends BaseHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(AdminHandler.class);
    private final AdminService adminService = new AdminService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        logRequest(exchange);

        if (!isAdmin(exchange)) {
            logger.warn("Unauthorized access attempt to admin API from: {}", exchange.getRemoteAddress());
            sendError(exchange, 403, "Forbidden: admin access only");
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if (path.endsWith("/config")) {
                if ("GET".equals(method)) handleGetConfig(exchange);
                else if ("PUT".equals(method)) handleUpdateConfig(exchange);
                else sendError(exchange, 405, "Method not allowed");
            } else if (path.endsWith("/users") && "GET".equals(method)) {
                handleListUsers(exchange);
            } else if (path.contains("/users/") && "DELETE".equals(method)) {
                handleDeleteUser(exchange, path);
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            logger.error("Admin handler error: {}", e.getMessage(), e);
            sendError(exchange, 500, "Internal server error");
        }
    }

    private void handleGetConfig(HttpExchange exchange) throws IOException {
        OtpConfig config = adminService.getOtpConfig();
        sendResponse(exchange, 200, Map.of(
                "codeLength", config.getCodeLength(),
                "ttlSeconds", config.getTtlSeconds()
        ));
    }

    private void handleUpdateConfig(HttpExchange exchange) throws IOException {
        Map body = parseBody(exchange, Map.class);
        Object codeLengthObj = body.get("codeLength");
        Object ttlObj = body.get("ttlSeconds");

        if (codeLengthObj == null || ttlObj == null) {
            sendError(exchange, 400, "codeLength and ttlSeconds are required");
            return;
        }

        try {
            int codeLength = ((Number) codeLengthObj).intValue();
            int ttlSeconds = ((Number) ttlObj).intValue();
            adminService.updateOtpConfig(codeLength, ttlSeconds);
            sendResponse(exchange, 200, Map.of("message", "Config updated successfully"));
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());
        }
    }

    private void handleListUsers(HttpExchange exchange) throws IOException {
        List<User> users = adminService.listUsers();
        List<Map<String, Object>> result = users.stream().map(u -> Map.<String, Object>of(
                "id", u.getId(),
                "login", u.getLogin(),
                "role", u.getRole().name()
        )).collect(Collectors.toList());
        sendResponse(exchange, 200, result);
    }

    private void handleDeleteUser(HttpExchange exchange, String path) throws IOException {
        // path like /admin/users/123
        String[] parts = path.split("/");
        try {
            Long userId = Long.parseLong(parts[parts.length - 1]);
            adminService.deleteUser(userId);
            sendResponse(exchange, 200, Map.of("message", "User deleted successfully"));
        } catch (NumberFormatException e) {
            sendError(exchange, 400, "Invalid user id");
        } catch (IllegalArgumentException e) {
            sendError(exchange, 404, e.getMessage());
        }
    }
}
