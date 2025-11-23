package com.example.demo.api.controller;


import com.example.demo.model.dto.JobRequestDTO;
import com.example.demo.model.dto.JobResponseDTO;
import com.example.demo.model.dto.JobResultDTO;
import com.example.demo.service.interfaces.JobService;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Slf4j
public class JobController {

    private final JobService jobService;


    @PostMapping
    public ResponseEntity<JobResponseDTO> createJob(
            @RequestBody JobRequestDTO request,
            HttpServletRequest httpReq) throws JsonProcessingException {

        String tenantId = (String) httpReq.getAttribute("tenantId");

        JobResponseDTO response = jobService.createJob(request, tenantId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResultDTO> getJob(
            @PathVariable UUID id) throws JsonProcessingException {
        return ResponseEntity.ok(jobService.getJob(id));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<JobResponseDTO> retryJob(@PathVariable UUID id) {
        return ResponseEntity.ok(jobService.retryJob(id));
    }

    @GetMapping
    public ResponseEntity<List<JobResultDTO>> listJobs(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tenantId) {

        List<JobResultDTO> jobs = jobService.listJobs(status, tenantId);
        return ResponseEntity.ok(jobs);
    }

}
