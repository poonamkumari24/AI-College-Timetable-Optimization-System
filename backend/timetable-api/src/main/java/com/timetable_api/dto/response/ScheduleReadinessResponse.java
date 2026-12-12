package com.timetable_api.dto.response;

import java.util.List;

public record ScheduleReadinessResponse(
        boolean ready,
        Long semesterId,
        List<Long> sectionIds,
        int requiredSessions,
        int requiredPeriods,
        int availablePeriodsPerSection,
        List<ScheduleReadinessIssue> blockingIssues,
        List<String> warnings) {
}
