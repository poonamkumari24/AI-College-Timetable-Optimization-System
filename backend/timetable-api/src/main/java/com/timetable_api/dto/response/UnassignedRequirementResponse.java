package com.timetable_api.dto.response;

public record UnassignedRequirementResponse(
        Long requirementId,
        Integer unitIndex,
        Long sectionId,
        String sectionName,
        Long subjectId,
        String subjectCode,
        String subjectName,
        String subjectType,
        Integer durationPeriods,
        Integer weeklyPeriods,
        String reason) {
}
