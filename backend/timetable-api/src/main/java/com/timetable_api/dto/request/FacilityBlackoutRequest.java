package com.timetable_api.dto.request;

import com.timetable_api.entity.FacilityBlackoutType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record FacilityBlackoutRequest(
        @NotNull Long roomId,
        Long semesterId,
        @NotNull FacilityBlackoutType blackoutType,
        LocalDate startDate,
        LocalDate endDate,
        String dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        Boolean recurringWeekly,
        Boolean active,
        @Size(max = 500) String reason,
        @Size(max = 500) String maintenanceDetails) {
}
