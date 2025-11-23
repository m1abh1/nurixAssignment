package com.example.demo.model.dto;

import lombok.Data;

@Data
public class JobRequestDTO {
    private String idempotencyKey;
    private OperationRequest payload;
    private Integer maxRetries;
    private Integer delayIntervalSeconds;
}

