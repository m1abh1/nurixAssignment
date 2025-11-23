package com.example.demo.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DeadLetterJobDTO {

    private UUID id;
    private UUID jobId;
    private String tenantId;
    private String idempotencyKey;

    private String requestPayload;
    private String errorMessage;

    private LocalDateTime createdAt;
    private LocalDateTime movedToDlqAt;
}

