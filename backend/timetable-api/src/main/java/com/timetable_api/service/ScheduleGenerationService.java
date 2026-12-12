package com.timetable_api.service;

import com.timetable_api.dto.request.ScheduleDraftRequest;
import com.timetable_api.dto.request.ScheduleReadinessRequest;
import com.timetable_api.dto.response.ScheduleDraftResponse;
import com.timetable_api.dto.response.ScheduleGenerationResponse;
import com.timetable_api.dto.response.ScheduleOptimizationRunResponse;
import com.timetable_api.dto.response.ScheduleReadinessResponse;
import org.springframework.stereotype.Service;

@Service
public class ScheduleGenerationService {
    private final ScheduleDraftService scheduleDraftService;
    private final ScheduleGenerationWorker generationWorker;

    public ScheduleGenerationService(
            ScheduleDraftService scheduleDraftService,
            ScheduleGenerationWorker generationWorker) {
        this.scheduleDraftService = scheduleDraftService;
        this.generationWorker = generationWorker;
    }

    public ScheduleGenerationResponse generate(ScheduleDraftRequest request) {
        ScheduleReadinessResponse readiness = scheduleDraftService.checkReadiness(
                new ScheduleReadinessRequest(
                        request.semesterId(), request.academicYear(), request.sectionIds()));
        if (!readiness.ready()) {
            return new ScheduleGenerationResponse(readiness, null, null);
        }

        ScheduleDraftResponse draft = scheduleDraftService.createDraft(request);
        ScheduleOptimizationRunResponse run =
                scheduleDraftService.startFreshOptimization(draft.id());
        try {
            generationWorker.run(draft.id(), run.id());
        } catch (RuntimeException exception) {
            String failure = exception.getMessage() == null
                    ? "The generation worker could not be scheduled."
                    : "The generation worker could not be scheduled: " + exception.getMessage();
            scheduleDraftService.failFreshOptimization(draft.id(), run.id(), failure);
            throw exception;
        }
        return new ScheduleGenerationResponse(readiness, draft, run);
    }
}
