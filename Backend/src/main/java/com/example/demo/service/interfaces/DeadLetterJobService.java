package com.example.demo.service.interfaces;

import com.example.demo.model.dto.DeadLetterJobDTO;

import java.util.List;
import java.util.UUID;

public interface DeadLetterJobService {
    List<DeadLetterJobDTO> listAll(String tenantId);
    DeadLetterJobDTO getOne(UUID id);
}

