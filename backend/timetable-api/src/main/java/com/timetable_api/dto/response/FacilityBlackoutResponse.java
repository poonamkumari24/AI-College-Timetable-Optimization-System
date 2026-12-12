package com.timetable_api.dto.response;

import com.timetable_api.entity.FacilityBlackoutType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record FacilityBlackoutResponse(
        Long id,
        Long roomId,
        String roomName,
        String roomCode,
        String building,
        Long semesterId,
        FacilityBlackoutType blackoutType,
        LocalDate startDate,
        LocalDate endDate,
        String dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        boolean recurringWeekly,
        boolean active,
        String reason,
        String maintenanceDetails,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
