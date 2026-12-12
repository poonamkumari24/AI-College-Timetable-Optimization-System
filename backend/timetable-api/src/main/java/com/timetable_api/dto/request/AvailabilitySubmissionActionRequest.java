package com.timetable_api.dto.request;

import jakarta.validation.constraints.Size;

public record AvailabilitySubmissionActionRequest(
        Long semesterId,
        @Size(max = 500) String remarks) {
}
