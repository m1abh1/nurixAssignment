package com.example.demo.service.interfaces;


import com.example.demo.model.dto.JobRequestDTO;
import com.example.demo.model.dto.JobResponseDTO;
import com.example.demo.model.dto.JobResultDTO;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.util.List;
import java.util.UUID;

public interface JobService {

    JobResponseDTO createJob(JobRequestDTO request, String tenantId) throws JsonProcessingException;

    JobResultDTO getJob(UUID id) throws JsonProcessingException;

    JobResponseDTO retryJob(UUID id);


    List<JobResultDTO> listJobs(String status, String tenantId);
}
