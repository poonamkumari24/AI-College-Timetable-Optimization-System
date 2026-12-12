package com.timetable_api.dto.response;

import com.timetable_api.entity.FacultyAvailabilityType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record FacultyAvailabilityResponse(
        Long id,
        Long facultyId,
        Long semesterId,
        String dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        FacultyAvailabilityType availabilityType,
        String note,
        Integer constraintPriority,
        boolean hardConstraint,
        LocalDate effectiveStartDate,
        LocalDate effectiveEndDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
