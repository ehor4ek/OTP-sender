package com.otpservice;

import com.otpservice.api.AdminHandler;
import com.otpservice.api.AuthHandler;
import com.otpservice.api.OtpHandler;
import com.otpservice.scheduler.OtpExpiryScheduler;
import com.otpservice.util.DatabaseConnection;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Properties;
import java.util.concurrent.Executors;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws IOException {
        // Load config
        int port = loadPort();

        // Initialize DB schema
        DatabaseConnection.initSchema();

        // Start expiry scheduler
        OtpExpiryScheduler scheduler = new OtpExpiryScheduler();
        scheduler.start();

        // Create HTTP server
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(10));

        // Register routes
        server.createContext("/auth/register", new AuthHandler());
        server.createContext("/auth/login", new AuthHandler());

        server.createContext("/admin/config", new AdminHandler());
        server.createContext("/admin/users", new AdminHandler());

        server.createContext("/otp/generate", new OtpHandler());
        server.createContext("/otp/validate", new OtpHandler());

        // Graceful shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Shutting down...");
            scheduler.stop();
            server.stop(2);
        }));

        server.start();
        logger.info("OTP Service started on port {}", port);
    }

    private static int loadPort() {
        try (InputStream is = Main.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            Properties props = new Properties();
            props.load(is);
            return Integer.parseInt(props.getProperty("server.port", "8080"));
        } catch (Exception e) {
            return 8080;
        }
    }
}
