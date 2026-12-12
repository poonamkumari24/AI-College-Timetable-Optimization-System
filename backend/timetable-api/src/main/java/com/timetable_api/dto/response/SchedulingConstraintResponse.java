package com.timetable_api.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

public record SchedulingConstraintResponse(
        int maxConsecutiveTeachingHours,
        LocalTime workingStart,
        LocalTime workingEnd,
        Set<DayOfWeek> workingDays,
        boolean mandatoryBreakEnabled,
        LocalTime breakStart,
        LocalTime breakEnd,
        boolean hardBreakConstraint,
        boolean fridayBlackoutEnabled,
        LocalTime fridayLatestEnd,
        boolean hardFridayConstraint,
        int minimumTravelMinutes,
        int softPreferenceWeight,
        boolean defaultsFromSuppliedDesign) {
}
