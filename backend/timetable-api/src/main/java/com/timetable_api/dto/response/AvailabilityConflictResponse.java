package com.timetable_api.dto.response;

public record AvailabilityConflictResponse(
        String resourceType,
        Long resourceId,
        String resourceName,
        String dayOfWeek,
        String startTime,
        String endTime,
        String conflictType,
        String explanation) {
}
