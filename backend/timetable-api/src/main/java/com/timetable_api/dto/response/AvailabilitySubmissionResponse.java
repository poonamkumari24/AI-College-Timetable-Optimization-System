package com.timetable_api.dto.response;

import com.timetable_api.entity.AvailabilitySubmissionStatus;
import java.time.LocalDateTime;

public record AvailabilitySubmissionResponse(
        Long facultyId,
        String facultyName,
        String employeeCode,
        Long departmentId,
        String departmentName,
        String designation,
        double weeklyScheduledHours,
        Integer maxWeeklyHours,
        AvailabilitySubmissionStatus status,
        LocalDateTime submittedAt,
        LocalDateTime verifiedAt,
        String remarks,
        long availabilityEntryCount) {
}
