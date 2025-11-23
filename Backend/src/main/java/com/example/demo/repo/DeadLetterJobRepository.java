package com.example.demo.repo;

import com.example.demo.model.entity.DeadLetterJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeadLetterJobRepository extends JpaRepository<DeadLetterJobEntity, UUID> {

    List<DeadLetterJobEntity> findByTenantId(String tenantId);

}

