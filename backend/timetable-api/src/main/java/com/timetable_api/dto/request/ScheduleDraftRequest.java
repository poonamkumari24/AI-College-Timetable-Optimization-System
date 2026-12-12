package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ScheduleDraftRequest(
        @NotNull Long semesterId,
        @NotBlank String academicYear,
        @NotEmpty List<Long> sectionIds,
        @NotBlank String name,
        String description) {
}
