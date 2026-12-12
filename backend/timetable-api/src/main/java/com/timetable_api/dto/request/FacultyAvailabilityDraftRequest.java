package com.timetable_api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record FacultyAvailabilityDraftRequest(
        Long semesterId,
        @NotNull List<@Valid FacultyAvailabilityRequest> entries) {
}
