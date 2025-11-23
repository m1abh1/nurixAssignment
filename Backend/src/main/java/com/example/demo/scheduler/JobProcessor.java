package com.example.demo.scheduler;

import com.example.demo.service.interfaces.WorkerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class JobProcessor {

    private final WorkerService workerService;

    public JobProcessor(WorkerService workerService) {
        this.workerService = workerService;
    }

    @Scheduled(fixedRateString = "${job.schedule-interval-ms}")
    public void execute() {
        try {
            log.debug("JobProcessor triggered");
            workerService.execute();
        } catch (Exception e) {
            log.error("Error running job processor", e);
        }
    }
}