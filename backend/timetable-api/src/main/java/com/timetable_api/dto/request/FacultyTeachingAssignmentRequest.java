package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotNull;

public record FacultyTeachingAssignmentRequest(
        @NotNull Long facultyId,
        @NotNull Long sectionSubjectId) {
}
