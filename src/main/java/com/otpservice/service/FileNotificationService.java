package com.otpservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FileNotificationService {
    private static final Logger logger = LoggerFactory.getLogger(FileNotificationService.class);
    private static final String FILE_PATH = "otp_codes.txt";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void saveCode(String operationId, String code) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_PATH, true))) {
            pw.printf("[%s] operationId=%s code=%s%n",
                    LocalDateTime.now().format(FMT), operationId, code);
            logger.info("OTP saved to file: operationId={}", operationId);
        } catch (IOException e) {
            logger.error("Failed to save OTP to file: {}", e.getMessage());
            throw new RuntimeException("Failed to write OTP to file", e);
        }
    }
}
