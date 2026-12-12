package com.timetable_api.dto.response;

public record ScheduleGenerationResponse(
        ScheduleReadinessResponse readiness,
        ScheduleDraftResponse draft,
        ScheduleOptimizationRunResponse run) {
}
