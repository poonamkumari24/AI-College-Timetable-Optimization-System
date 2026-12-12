package com.timetable_api.dto.response;

public record FacultySubjectResponse(
        Long id,
        Long facultyId,
        String facultyName,
        Long subjectId,
        String subjectCode,
        String subjectName) {
}
