package com.timetable_api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

public record SchedulingConstraintRequest(
        @Min(1) @Max(12) int maxConsecutiveTeachingHours,
        @NotNull LocalTime workingStart,
        @NotNull LocalTime workingEnd,
        @NotNull Set<DayOfWeek> workingDays,
        boolean mandatoryBreakEnabled,
        @NotNull LocalTime breakStart,
        @NotNull LocalTime breakEnd,
        boolean hardBreakConstraint,
        boolean fridayBlackoutEnabled,
        @NotNull LocalTime fridayLatestEnd,
        boolean hardFridayConstraint,
        @Min(0) @Max(240) int minimumTravelMinutes,
        @Min(0) @Max(10000) int softPreferenceWeight) {
}
