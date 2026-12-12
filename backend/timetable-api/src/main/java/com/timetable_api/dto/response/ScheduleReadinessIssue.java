package com.timetable_api.dto.response;

public record ScheduleReadinessIssue(
        String code,
        String message,
        Long sectionId,
        String sectionName,
        Long subjectId,
        String subjectCode) {
}
