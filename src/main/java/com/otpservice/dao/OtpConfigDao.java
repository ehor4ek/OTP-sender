package com.otpservice.dao;

import com.otpservice.model.OtpConfig;
import com.otpservice.util.DatabaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;

public class OtpConfigDao {
    private static final Logger logger = LoggerFactory.getLogger(OtpConfigDao.class);

    public OtpConfig get() {
        String sql = "SELECT * FROM otp_config LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                OtpConfig cfg = new OtpConfig();
                cfg.setId(rs.getLong("id"));
                cfg.setCodeLength(rs.getInt("code_length"));
                cfg.setTtlSeconds(rs.getInt("ttl_seconds"));
                return cfg;
            }
        } catch (SQLException e) {
            logger.error("Error getting OTP config: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        // return defaults if somehow empty
        return new OtpConfig(6, 300);
    }

    public void update(int codeLength, int ttlSeconds) {
        String sql = "UPDATE otp_config SET code_length = ?, ttl_seconds = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, codeLength);
            ps.setInt(2, ttlSeconds);
            ps.executeUpdate();
            logger.info("OTP config updated: codeLength={}, ttlSeconds={}", codeLength, ttlSeconds);
        } catch (SQLException e) {
            logger.error("Error updating OTP config: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
