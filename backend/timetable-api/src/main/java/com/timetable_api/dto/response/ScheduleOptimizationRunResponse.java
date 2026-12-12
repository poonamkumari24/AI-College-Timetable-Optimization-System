package com.timetable_api.dto.response;

import com.timetable_api.entity.ScheduleRunStatus;
import java.time.LocalDateTime;

public record ScheduleOptimizationRunResponse(
        Long id,
        Long draftId,
        ScheduleRunStatus status,
        String algorithmName,
        String solverStatus,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        Long evaluations,
        Long branches,
        Long solverConflicts,
        Double objectiveValue,
        Double elapsedSeconds,
        Integer placedRequirements,
        Integer unplacedRequirements,
        String failureDetails) {
}
