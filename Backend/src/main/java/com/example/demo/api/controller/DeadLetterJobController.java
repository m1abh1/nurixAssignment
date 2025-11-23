package com.example.demo.api.controller;


import com.example.demo.model.dto.DeadLetterJobDTO;
import com.example.demo.service.interfaces.DeadLetterJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/dlq")
@RequiredArgsConstructor
public class DeadLetterJobController {

    private final DeadLetterJobService deadLetterJobService;

    @GetMapping
    public ResponseEntity<List<DeadLetterJobDTO>> listDlq(
            @RequestParam(required = false) String tenantId
    ) {
        return ResponseEntity.ok(deadLetterJobService.listAll(tenantId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeadLetterJobDTO> getDlqJob(@PathVariable UUID id) {
        return ResponseEntity.ok(deadLetterJobService.getOne(id));
    }
}
