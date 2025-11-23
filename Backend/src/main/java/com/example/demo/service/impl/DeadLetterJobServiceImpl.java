package com.example.demo.service.impl;

import com.example.demo.model.dto.DeadLetterJobDTO;
import com.example.demo.model.entity.DeadLetterJobEntity;
import com.example.demo.repo.DeadLetterJobRepository;
import com.example.demo.service.interfaces.DeadLetterJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeadLetterJobServiceImpl implements DeadLetterJobService {

    private final DeadLetterJobRepository deadRepo;

    @Override
    public List<DeadLetterJobDTO> listAll(String tenantId) {
        List<DeadLetterJobEntity> list;

        if (tenantId != null && !tenantId.isBlank()) {
            list = deadRepo.findByTenantId(tenantId);
        } else {
            list = deadRepo.findAll();
        }

        return list.stream()
                .map(this::toDto)
                .toList();
    }


    @Override
    public DeadLetterJobDTO getOne(UUID id) {
        DeadLetterJobEntity e = deadRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("DLQ job not found"));
        return toDto(e);
    }

    private DeadLetterJobDTO toDto(DeadLetterJobEntity e) {
        return DeadLetterJobDTO.builder()
                .id(e.getId())
                .jobId(e.getJobId())
                .tenantId(e.getTenantId())
                .idempotencyKey(e.getIdempotencyKey())
                .requestPayload(e.getRequestPayload())
                .errorMessage(e.getErrorMessage())
                .createdAt(e.getCreatedAt())
                .movedToDlqAt(e.getMovedToDlqAt())
                .build();
    }
}
