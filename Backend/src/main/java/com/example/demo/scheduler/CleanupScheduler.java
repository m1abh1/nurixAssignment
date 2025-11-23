package com.example.demo.scheduler;

import com.example.demo.service.interfaces.CleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CleanupScheduler {

    private final CleanupService cleanupService;

    @Scheduled(fixedDelayString = "${job.cleanup-interval-ms:30000}")
    public void runDlqCleanup() {
        try {
            cleanupService.moveFailedJobsToDlq();
        } catch (Exception e) {
            log.error("Error running DLQ cleanup scheduler", e);
        }
    }
}
