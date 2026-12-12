package com.timetable_api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class ScheduleGenerationWorker {
    private static final Logger logger = LoggerFactory.getLogger(ScheduleGenerationWorker.class);
    private final ScheduleDraftService scheduleDraftService;

    public ScheduleGenerationWorker(ScheduleDraftService scheduleDraftService) {
        this.scheduleDraftService = scheduleDraftService;
    }

    @Async("schedulingTaskExecutor")
    public void run(Long draftId, Long runId) {
        try {
            scheduleDraftService.completeFreshOptimization(draftId, runId);
        } catch (RuntimeException exception) {
            String failure = exception.getMessage() == null
                    ? "The asynchronous timetable generation failed unexpectedly."
                    : exception.getMessage();
            try {
                scheduleDraftService.failFreshOptimization(draftId, runId, failure);
            } catch (RuntimeException persistenceException) {
                exception.addSuppressed(persistenceException);
                logger.error("Could not persist the failed timetable generation status for run {}.", runId, exception);
                return;
            }
            logger.error("Asynchronous timetable generation failed for draft {} and run {}.", draftId, runId, exception);
        }
    }
}
