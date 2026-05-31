package com.otpservice.model;

import java.time.LocalDateTime;

public class OtpCode {
    private Long id;
    private Long userId;
    private String operationId;
    private String code;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    public enum Status {
        ACTIVE, EXPIRED, USED
    }

    public OtpCode() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getOperationId() { return operationId; }
    public void setOperationId(String operationId) { this.operationId = operationId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
