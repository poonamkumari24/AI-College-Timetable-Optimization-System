package com.timetable_api.dto.response;

import java.util.List;

public record ScheduleValidationResponse(
        boolean valid,
        int totalRequirements,
        int assignedRequirements,
        int unassignedRequirements,
        int hardConflictCount,
        List<UnassignedRequirementResponse> unassigned,
        List<ScheduleConflictResponse> conflicts) {
}
