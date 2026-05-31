package com.otpservice.api;

import com.otpservice.service.OtpService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class OtpHandler extends BaseHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(OtpHandler.class);
    private final OtpService otpService = new OtpService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        logRequest(exchange);

        if (!isAuthenticated(exchange)) {
            sendError(exchange, 401, "Unauthorized: missing or invalid token");
            return;
        }

        if (isAdmin(exchange)) {
            sendError(exchange, 403, "Forbidden: admins cannot use user OTP API");
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if ("POST".equals(method) && path.endsWith("/generate")) {
                handleGenerate(exchange);
            } else if ("POST".equals(method) && path.endsWith("/validate")) {
                handleValidate(exchange);
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            logger.error("OTP handler error: {}", e.getMessage(), e);
            sendError(exchange, 500, "Internal server error");
        }
    }

    private void handleGenerate(HttpExchange exchange) throws IOException {
        Map body = parseBody(exchange, Map.class);
        String operationId = (String) body.get("operationId");
        String channelStr = (String) body.get("channel");
        String destination = (String) body.get("destination");

        if (operationId == null || channelStr == null) {
            sendError(exchange, 400, "operationId and channel are required");
            return;
        }

        OtpService.Channel channel;
        try {
            channel = OtpService.Channel.valueOf(channelStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, "Invalid channel. Use: EMAIL, SMS, FILE");
            return;
        }

        if ((channel == OtpService.Channel.EMAIL || channel == OtpService.Channel.SMS)
                && (destination == null || destination.isBlank())) {
            sendError(exchange, 400, "destination is required for EMAIL and SMS channels");
            return;
        }

        Long userId = getUserId(exchange);
        try {
            var otp = otpService.generateAndSend(userId, operationId, channel,
                    destination != null ? destination : "");
            logger.info("OTP generated: userId={}, operationId={}, channel={}", userId, operationId, channel);
            sendResponse(exchange, 201, Map.of(
                    "operationId", otp.getOperationId(),
                    "status", otp.getStatus().name(),
                    "expiresAt", otp.getExpiresAt().toString()
            ));
        } catch (Exception e) {
            logger.error("Failed to generate/send OTP: {}", e.getMessage());
            sendError(exchange, 500, "Failed to send OTP: " + e.getMessage());
        }
    }

    private void handleValidate(HttpExchange exchange) throws IOException {
        Map body = parseBody(exchange, Map.class);
        String code = (String) body.get("code");
        String operationId = (String) body.get("operationId");

        if (code == null || operationId == null) {
            sendError(exchange, 400, "code and operationId are required");
            return;
        }

        boolean valid = otpService.validateCode(code, operationId);
        if (valid) {
            sendResponse(exchange, 200, Map.of("valid", true, "message", "Code validated successfully"));
        } else {
            sendResponse(exchange, 200, Map.of("valid", false, "message", "Invalid, expired, or already used code"));
        }
    }
}
