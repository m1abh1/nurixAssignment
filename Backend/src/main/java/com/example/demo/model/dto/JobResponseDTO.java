package com.example.demo.model.dto;

import com.example.demo.model.enums.Status;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class JobResponseDTO {

    private UUID jobId;
    private Status status;
    private String message;
}
