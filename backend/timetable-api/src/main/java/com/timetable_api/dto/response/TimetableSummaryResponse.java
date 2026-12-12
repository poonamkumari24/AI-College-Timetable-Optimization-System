package com.timetable_api.dto.response;

public record TimetableSummaryResponse(
        Long timetableId,
        String status,
        int sectionCount,
        int totalSessions,
        int uniqueSubjects,
        int facultyCount,
        int roomCount,
        int hardConflictCount) {
}
