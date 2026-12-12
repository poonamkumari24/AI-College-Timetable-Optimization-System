package com.timetable_api.dto.response;

public record ScheduleSummaryResponse(
        Long draftId,
        String status,
        int totalRequirements,
        int assignedRequirements,
        int unassignedRequirements,
        int hardConflictCount,
        int activeFacultyCount,
        int activeRoomCount,
        int availableTimeSlotCount) {
}
