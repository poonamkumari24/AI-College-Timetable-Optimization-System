package com.timetable_api.dto.response;

import java.util.List;

public record FacultyAvailabilityWeeklyResponse(
        Long facultyId,
        Long semesterId,
        List<FacultyAvailabilityResponse> availability,
        List<TimetableEntryResponse> assignments,
        List<TimeSlotResponse> timeSlots,
        SchedulingConstraintResponse constraints,
        List<AvailabilityConflictResponse> conflicts) {
}
