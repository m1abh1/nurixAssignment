package com.example.demo.service.impl;

import com.example.demo.model.dto.JobRequestDTO;
import com.example.demo.model.dto.JobResponseDTO;
import com.example.demo.model.dto.JobResultDTO;
import com.example.demo.model.dto.OperationRequest;
import com.example.demo.model.entity.JobEntity;
import com.example.demo.model.enums.Status;
import com.example.demo.repo.JobRepository;
import com.example.demo.service.interfaces.JobService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final ObjectMapper objectMapper;

    @Override
    public JobResponseDTO createJob(JobRequestDTO request, String tenantId) throws JsonProcessingException {

        if(isDuplicate(tenantId, request.getIdempotencyKey())) {
            log.info("duplicate request received");
            return null;
        }

        JobEntity job = new JobEntity();
        job.setTenantId(tenantId);
        job.setIdempotencyKey(request.getIdempotencyKey());
        job.setRequestPayload(objectMapper.writeValueAsString(request.getPayload()));
        job.setStatus(Status.PENDING);
        job.setRetries(0);
        job.setMaxRetries(request.getMaxRetries());
        job.setDelayIntervalSeconds(request.getDelayIntervalSeconds());
        job.setContextId(UUID.randomUUID());
        job.setNextPollingAt(LocalDateTime.now());

        jobRepository.save(job);

        return JobResponseDTO.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .message("Job successfully created")
                .build();
    }

    @Override
    public JobResultDTO getJob(UUID id) throws JsonProcessingException {
        JobEntity job = jobRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));

        return JobResultDTO.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .retries(job.getRetries())
                .operationRequest(objectMapper.readValue(job.getRequestPayload(), OperationRequest.class))
                .result(job.getResult())
                .tenantId(job.getTenantId())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .errorMessage(job.getErrorMessage())
                .build();
    }

    @Override
    public JobResponseDTO retryJob(UUID id) {
        JobEntity job = jobRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));

        if (job.getStatus() != Status.ERROR) {
            return JobResponseDTO.builder()
                    .jobId(job.getId())
                    .status(job.getStatus())
                    .message("Job is not in ERROR state; cannot retry")
                    .build();
        }

        job.setStatus(Status.RETRY);
        job.setLeaseOwner(null);
        job.setLeaseUntil(null);
        job.setNextPollingAt(LocalDateTime.now());
        job.setErrorMessage(null);

        jobRepository.save(job);

        return JobResponseDTO.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .message("Retry scheduled")
                .build();
    }


    @Override
    public List<JobResultDTO> listJobs(String status, String tenantId){
        List<JobEntity> jobs;

        if (status == null && tenantId == null) {
            jobs = jobRepository.findAll();
        } else if (status != null && tenantId != null) {
            jobs = jobRepository.findByStatusAndTenantId(Status.valueOf(status), tenantId);
        } else if (status != null) {
            jobs = jobRepository.findByStatus(Status.valueOf(status));
        } else {
            jobs = jobRepository.findByTenantId(tenantId);
        }

        return jobs.stream()
                .map(job -> {
                    try {
                        return JobResultDTO.builder()
                                .jobId(job.getId())
                                .status(job.getStatus())
                                .retries(job.getRetries())
                                .operationRequest(objectMapper.readValue(job.getRequestPayload(), OperationRequest.class))
                                .result(job.getResult())
                                .tenantId(job.getTenantId())
                                .createdAt(job.getCreatedAt())
                                .updatedAt(job.getUpdatedAt())
                                .errorMessage(job.getErrorMessage())
                                .build();
                    } catch (JsonProcessingException e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();
    }

    private boolean isDuplicate(String tenantId, String idempotencyKey) {
        if(idempotencyKey == null || idempotencyKey.isEmpty()) return false;
        return jobRepository.existsByTenantIdAndIdempotencyKey(tenantId, idempotencyKey);
    }
}
