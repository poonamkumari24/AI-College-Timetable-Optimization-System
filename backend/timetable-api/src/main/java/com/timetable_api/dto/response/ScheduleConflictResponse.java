package com.timetable_api.dto.response;

import java.util.List;

public record ScheduleConflictResponse(
        String type,
        String severity,
        String message,
        List<Long> assignmentIds) {
}
