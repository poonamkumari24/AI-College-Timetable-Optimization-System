package com.timetable_api.dto.response;

public record FacultyTeachingAssignmentResponse(
        Long id,
        Long facultyId,
        String facultyName,
        Long sectionSubjectId,
        Long sectionId,
        String sectionName,
        Long semesterId,
        Integer semesterNumber,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Integer weeklyPeriods) {
}
