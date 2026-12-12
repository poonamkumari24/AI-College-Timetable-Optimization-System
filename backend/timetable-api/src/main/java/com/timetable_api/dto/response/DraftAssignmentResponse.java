package com.timetable_api.dto.response;

import java.time.LocalDateTime;

public record DraftAssignmentResponse(
        Long id,
        Long requirementId,
        Integer unitIndex,
        Long sectionId,
        String sectionName,
        Long subjectId,
        String subjectCode,
        String subjectName,
        String subjectType,
        Long facultyId,
        String facultyName,
        Long roomId,
        String roomName,
        Long timeSlotId,
        String dayOfWeek,
        Integer periodNumber,
        String startTime,
        String endTime,
        Integer durationPeriods,
        Boolean locked,
        String placementSource,
        LocalDateTime updatedAt) {
}
