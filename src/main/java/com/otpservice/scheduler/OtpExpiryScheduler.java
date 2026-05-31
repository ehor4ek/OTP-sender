package com.otpservice.scheduler;

import com.otpservice.dao.OtpCodeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class OtpExpiryScheduler {
    private static final Logger logger = LoggerFactory.getLogger(OtpExpiryScheduler.class);
    private final OtpCodeDao otpCodeDao = new OtpCodeDao();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public void start() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                int count = otpCodeDao.expireOldCodes();
                if (count > 0) {
                    logger.info("Scheduler: marked {} OTP code(s) as EXPIRED", count);
                }
            } catch (Exception e) {
                logger.error("Scheduler error during OTP expiry check: {}", e.getMessage());
            }
        }, 60, 60, TimeUnit.SECONDS);
        logger.info("OTP expiry scheduler started (interval: 60s)");
    }

    public void stop() {
        scheduler.shutdown();
        logger.info("OTP expiry scheduler stopped");
    }
}
