package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotNull;

public class FacultySubjectRequest {
    @NotNull private Long facultyId;
    @NotNull private Long subjectId;

    public Long getFacultyId() { return facultyId; }
    public Long getSubjectId() { return subjectId; }
    public void setFacultyId(Long facultyId) { this.facultyId = facultyId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
}
