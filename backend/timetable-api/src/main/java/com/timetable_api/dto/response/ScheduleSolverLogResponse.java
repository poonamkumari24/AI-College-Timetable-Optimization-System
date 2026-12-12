package com.timetable_api.dto.response;

import java.time.LocalDateTime;

public record ScheduleSolverLogResponse(
        Long id,
        Long runId,
        String eventType,
        String message,
        LocalDateTime createdAt) {
}
