package com.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "dead_letter_jobs")
@Data
public class DeadLetterJobEntity {

    @Id
    @GeneratedValue
    private UUID id;

    private String tenantId;
    private String idempotencyKey;

    @Column(columnDefinition = "TEXT")
    private String requestPayload;

    private String errorMessage;

    private LocalDateTime createdAt;
    private LocalDateTime movedToDlqAt;

    private UUID JobId;
}
