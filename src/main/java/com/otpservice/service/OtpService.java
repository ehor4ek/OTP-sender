package com.otpservice.service;

import com.otpservice.dao.OtpCodeDao;
import com.otpservice.dao.OtpConfigDao;
import com.otpservice.model.OtpCode;
import com.otpservice.model.OtpConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpService {
    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);
    private final OtpCodeDao otpCodeDao = new OtpCodeDao();
    private final OtpConfigDao otpConfigDao = new OtpConfigDao();
    private final EmailNotificationService emailService = new EmailNotificationService();
    private final SmsNotificationService smsService = new SmsNotificationService();
    private final FileNotificationService fileService = new FileNotificationService();
    private final SecureRandom random = new SecureRandom();

    public enum Channel {
        EMAIL, SMS, FILE
    }

    public OtpCode generateAndSend(Long userId, String operationId, Channel channel, String destination) {
        OtpConfig config = otpConfigDao.get();
        String code = generateCode(config.getCodeLength());

        OtpCode otp = new OtpCode();
        otp.setUserId(userId);
        otp.setOperationId(operationId);
        otp.setCode(code);
        otp.setStatus(OtpCode.Status.ACTIVE);
        otp.setCreatedAt(LocalDateTime.now());
        otp.setExpiresAt(LocalDateTime.now().plusSeconds(config.getTtlSeconds()));
        otpCodeDao.save(otp);

        switch (channel) {
            case EMAIL -> emailService.sendCode(destination, code);
            case SMS -> smsService.sendCode(destination, code);
            case FILE -> fileService.saveCode(operationId, code);
        }

        logger.info("OTP generated and sent: userId={}, operationId={}, channel={}", userId, operationId, channel);
        return otp;
    }

    public boolean validateCode(String code, String operationId) {
        Optional<OtpCode> otpOpt = otpCodeDao.findActiveByCodeAndOperation(code, operationId);
        if (otpOpt.isEmpty()) {
            logger.warn("OTP validation failed: not found or not active. operationId={}", operationId);
            return false;
        }
        OtpCode otp = otpOpt.get();
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            otpCodeDao.updateStatus(otp.getId(), OtpCode.Status.EXPIRED);
            logger.warn("OTP validation failed: expired. operationId={}", operationId);
            return false;
        }
        otpCodeDao.updateStatus(otp.getId(), OtpCode.Status.USED);
        logger.info("OTP validated successfully: operationId={}", operationId);
        return true;
    }

    private String generateCode(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
