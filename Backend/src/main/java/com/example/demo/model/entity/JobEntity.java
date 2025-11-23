package com.example.demo.model.entity;

import com.example.demo.model.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;



@Entity
@Data
@Table(name = "job_requests")
public class JobEntity {

    @Id
    @GeneratedValue
    private UUID id;

    private String tenantId;
    private String idempotencyKey;

    @Column(columnDefinition = "json")
    private String requestPayload;

    private String result;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime nextPollingAt;

    private String leaseOwner;
    private LocalDateTime leaseUntil;

    @Enumerated(EnumType.STRING)
    private Status status;

    private int retries;
    private int maxRetries;
    private int delayIntervalSeconds;

    private UUID contextId;

    @Column(columnDefinition = "text")
    private String errorMessage;


    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        nextPollingAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

