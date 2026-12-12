package com.timetable_api.dto.response;

import java.util.List;

public record TimetableValidationResponse(
        boolean valid,
        int hardConflictCount,
        List<TimetableConflictResponse> conflicts) {
}
