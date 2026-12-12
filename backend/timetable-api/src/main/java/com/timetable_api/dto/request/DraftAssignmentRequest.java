package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotNull;

public record DraftAssignmentRequest(
        @NotNull Long requirementId,
        @NotNull Integer unitIndex,
        @NotNull Long facultyId,
        @NotNull Long roomId,
        @NotNull Long timeSlotId,
        Boolean locked) {
}
