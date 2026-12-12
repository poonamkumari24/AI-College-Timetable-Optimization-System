package com.timetable_api.dto.response;

import java.util.List;

public record TimetableConflictResponse(
        String code,
        String message,
        List<Long> entryIds,
        String dayOfWeek,
        Integer periodNumber) {
}
