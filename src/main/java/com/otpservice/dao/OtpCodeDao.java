package com.otpservice.dao;

import com.otpservice.model.OtpCode;
import com.otpservice.util.DatabaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {
    private static final Logger logger = LoggerFactory.getLogger(OtpCodeDao.class);

    public void save(OtpCode otp) {
        String sql = "INSERT INTO otp_codes (user_id, operation_id, code, status, created_at, expires_at) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, otp.getUserId());
            ps.setString(2, otp.getOperationId());
            ps.setString(3, otp.getCode());
            ps.setString(4, otp.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(otp.getCreatedAt()));
            ps.setTimestamp(6, Timestamp.valueOf(otp.getExpiresAt()));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) otp.setId(rs.getLong("id"));
            logger.info("OTP saved: operationId={}, userId={}", otp.getOperationId(), otp.getUserId());
        } catch (SQLException e) {
            logger.error("Error saving OTP code: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public Optional<OtpCode> findActiveByCodeAndOperation(String code, String operationId) {
        String sql = "SELECT * FROM otp_codes WHERE code = ? AND operation_id = ? AND status = 'ACTIVE' LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, operationId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            logger.error("Error finding OTP code: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public void updateStatus(Long id, OtpCode.Status status) {
        String sql = "UPDATE otp_codes SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
            logger.debug("OTP status updated: id={}, status={}", id, status);
        } catch (SQLException e) {
            logger.error("Error updating OTP status: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public int expireOldCodes() {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' " +
                "WHERE status = 'ACTIVE' AND expires_at < ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            int count = ps.executeUpdate();
            if (count > 0) logger.info("Expired {} OTP codes", count);
            return count;
        } catch (SQLException e) {
            logger.error("Error expiring OTP codes: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public void deleteByUserId(Long userId) {
        String sql = "DELETE FROM otp_codes WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
            logger.info("Deleted OTP codes for userId={}", userId);
        } catch (SQLException e) {
            logger.error("Error deleting OTP codes: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private OtpCode mapRow(ResultSet rs) throws SQLException {
        OtpCode o = new OtpCode();
        o.setId(rs.getLong("id"));
        o.setUserId(rs.getLong("user_id"));
        o.setOperationId(rs.getString("operation_id"));
        o.setCode(rs.getString("code"));
        o.setStatus(OtpCode.Status.valueOf(rs.getString("status")));
        o.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        o.setExpiresAt(rs.getTimestamp("expires_at").toLocalDateTime());
        return o;
    }
}
