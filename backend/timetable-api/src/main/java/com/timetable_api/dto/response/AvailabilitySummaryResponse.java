package com.timetable_api.dto.response;

public record AvailabilitySummaryResponse(
        long submittedFaculty,
        long eligibleFaculty,
        long pendingVerification,
        long protectedTimeSlots,
        long activeBlackouts,
        Double preferenceSatisfactionPercent,
        boolean preferenceSatisfactionEvaluated) {
}
