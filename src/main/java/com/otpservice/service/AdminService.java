package com.otpservice.service;

import com.otpservice.dao.OtpCodeDao;
import com.otpservice.dao.OtpConfigDao;
import com.otpservice.dao.UserDao;
import com.otpservice.model.OtpConfig;
import com.otpservice.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class AdminService {
    private static final Logger logger = LoggerFactory.getLogger(AdminService.class);
    private final UserDao userDao = new UserDao();
    private final OtpCodeDao otpCodeDao = new OtpCodeDao();
    private final OtpConfigDao otpConfigDao = new OtpConfigDao();

    public OtpConfig getOtpConfig() {
        return otpConfigDao.get();
    }

    public void updateOtpConfig(int codeLength, int ttlSeconds) {
        if (codeLength < 4 || codeLength > 12) {
            throw new IllegalArgumentException("Code length must be between 4 and 12");
        }
        if (ttlSeconds < 30) {
            throw new IllegalArgumentException("TTL must be at least 30 seconds");
        }
        otpConfigDao.update(codeLength, ttlSeconds);
        logger.info("OTP config updated by admin: codeLength={}, ttlSeconds={}", codeLength, ttlSeconds);
    }

    public List<User> listUsers() {
        return userDao.findAllNonAdmins();
    }

    public void deleteUser(Long userId) {
        userDao.findById(userId).orElseThrow(() ->
                new IllegalArgumentException("User not found: " + userId));
        otpCodeDao.deleteByUserId(userId);
        userDao.delete(userId);
        logger.info("User and their OTPs deleted by admin: userId={}", userId);
    }
}
