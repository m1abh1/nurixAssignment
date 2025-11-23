package com.example.demo.service.impl;

import com.example.demo.model.entity.DeadLetterJobEntity;
import com.example.demo.model.entity.JobEntity;
import com.example.demo.repo.DeadLetterJobRepository;
import com.example.demo.repo.JobRepository;
import com.example.demo.service.interfaces.CleanupService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CleanupServiceImpl implements CleanupService {

    private final JobRepository jobRepository;
    private final DeadLetterJobRepository deadLetterJobRepository;

    @Override
    @Transactional
    public void moveFailedJobsToDlq() {

        List<JobEntity> failedJobs = jobRepository.findDlqEligibleJobs();

        if (failedJobs.isEmpty()) {
            return;
        }

        log.info("DLQ Cleanup: Found {} jobs to move", failedJobs.size());

        for (JobEntity job : failedJobs) {

            DeadLetterJobEntity dlq = new DeadLetterJobEntity();
            dlq.setJobId(job.getId());
            dlq.setTenantId(job.getTenantId());
            dlq.setIdempotencyKey(job.getIdempotencyKey());
            dlq.setRequestPayload(job.getRequestPayload());
            dlq.setErrorMessage(job.getErrorMessage());
            dlq.setCreatedAt(job.getCreatedAt());
            dlq.setMovedToDlqAt(LocalDateTime.now());

            deadLetterJobRepository.save(dlq);

            jobRepository.delete(job);

            log.warn("Moved job={} to DLQ and deleted from main table", job.getId());
        }
    }
}
