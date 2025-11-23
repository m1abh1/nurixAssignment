package com.example.demo.model.dto;

import com.example.demo.model.enums.Status;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class JobResultDTO {

    private UUID jobId;
    private Status status;
    private Integer retries;
    private String result;

    private OperationRequest operationRequest;
    private String errorMessage;

    private String tenantId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


