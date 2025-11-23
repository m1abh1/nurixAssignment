package com.example.demo.service.impl;

import com.example.demo.config.JobConfig;
import com.example.demo.model.dto.OperationRequest;
import com.example.demo.model.entity.JobEntity;
import com.example.demo.model.enums.Status;
import com.example.demo.repo.JobRepository;
import com.example.demo.service.interfaces.WorkerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
public class WorkerServiceImpl implements WorkerService {

    private ExecutorService executorService;
    private final JobRepository jobRepository;
    private final JobConfig jobConfig;
    private final ObjectMapper objectMapper;


    public WorkerServiceImpl(JobRepository jobRepository, JobConfig jobConfig, ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.jobConfig = jobConfig;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        this.executorService = Executors.newFixedThreadPool(jobConfig.getThreadPoolSize());
        log.info("Worker using ownerId={}, batchSize={}, leaseSeconds={}",
                jobConfig.getOwnerId(),
                jobConfig.getBatchSize(),
                jobConfig.getLeaseSeconds());
    }


    @Transactional
    @Override
    public void execute() {
        log.info("{} started executing at {}", jobConfig.getOwnerId(), LocalDateTime.now());
        List<JobEntity> jobs = acquireJobs();
        log.info("found {} jobs to process", jobs.size());

        for (JobEntity job : jobs) {
            executorService.submit(() -> processJob(job));
        }

    }

    private void processJob(JobEntity job) {

        try {
            // Deserialize request payload into OperationRequest
            OperationRequest request =
                    objectMapper.readValue(job.getRequestPayload(), OperationRequest.class);

            // Generate random number from 1 to 10
            int random = ThreadLocalRandom.current().nextInt(1, 11);

            log.info("Processing job={} | random={}", job.getId(), random);

            if (random <= 4) {
                // SUCCESS
                String result = processOperation(request);
                job.setResult(result);
                job.setStatus(Status.COMPLETED);
                job.setErrorMessage(null);
                job.setLeaseOwner(null);
                job.setLeaseUntil(null);
                job.setUpdatedAt(LocalDateTime.now());

                jobRepository.save(job);
                log.info("Job {} completed successfully", job.getId());
            }

            else if (random <= 7) {
                // RETRY
                job.setStatus(Status.RETRY);
                job.setRetries(job.getRetries() + 1);
                job.setNextPollingAt(LocalDateTime.now().plusSeconds(job.getDelayIntervalSeconds()));
                job.setLeaseOwner(null);
                job.setLeaseUntil(null);
                job.setUpdatedAt(LocalDateTime.now());

                jobRepository.save(job);
                log.warn("Job {} marked for retry. retries={}", job.getId(), job.getRetries());
            }

            else {
                // ERROR
                job.setStatus(Status.ERROR);
                job.setErrorMessage("Simulated processing error occurred");
                job.setLeaseOwner(null);
                job.setLeaseUntil(null);
                job.setUpdatedAt(LocalDateTime.now());

                jobRepository.save(job);
                log.error("Job {} failed with ERROR", job.getId());
            }

        } catch (Exception e) {
            log.error("Unexpected exception while processing job {}", job.getId(), e);

            // mark job as ERROR
            job.setStatus(Status.ERROR);
            job.setErrorMessage("Unexpected worker failure: " + e.getMessage());
            job.setLeaseOwner(null);
            job.setLeaseUntil(null);
            job.setUpdatedAt(LocalDateTime.now());

            jobRepository.save(job);
        }
    }

    private String processOperation(OperationRequest request) {

        return switch (request.getOperation()) {
            case UPPERCASE -> request.getInput().toUpperCase();
            case LOWERCASE -> request.getInput().toLowerCase();
            case REVERSE   -> new StringBuilder(request.getInput()).reverse().toString();
        };
    }


    private List<JobEntity> acquireJobs() {
        List<JobEntity> jobs = jobRepository.pollAndLock(jobConfig.getBatchSize());
        if(jobs.isEmpty()) return jobs;

        List<UUID> ids = jobs.stream().map(JobEntity::getId).toList();
        jobRepository.leaseJobs(jobConfig.getOwnerId(), jobConfig.getLeaseSeconds(), ids);
        return jobs;
    }
}
