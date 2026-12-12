package com.timetable_api.dto.response;

import com.timetable_api.entity.ScheduleDraftStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ScheduleDraftResponse(
        Long id,
        String name,
        String description,
        Long semesterId,
        String semesterLabel,
        String academicYear,
        List<Long> sectionIds,
        ScheduleDraftStatus status,
        Long version,
        Long committedTimetableId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
