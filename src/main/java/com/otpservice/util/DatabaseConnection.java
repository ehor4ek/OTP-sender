package com.otpservice.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnection.class);
    private static String url;
    private static String username;
    private static String password;

    static {
        try (InputStream is = DatabaseConnection.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            Properties props = new Properties();
            props.load(is);
            url = props.getProperty("db.url");
            username = props.getProperty("db.username");
            password = props.getProperty("db.password");
        } catch (IOException e) {
            throw new RuntimeException("Failed to load database config", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    public static void initSchema() {
        try (InputStream is = DatabaseConnection.class.getClassLoader()
                .getResourceAsStream("schema.sql");
             Connection conn = getConnection()) {
            if (is == null) {
                logger.warn("schema.sql not found");
                return;
            }
            String sql = new String(is.readAllBytes());
            conn.createStatement().execute(sql);
            logger.info("Database schema initialized");
        } catch (Exception e) {
            logger.error("Failed to initialize schema", e);
            throw new RuntimeException(e);
        }
    }
}
