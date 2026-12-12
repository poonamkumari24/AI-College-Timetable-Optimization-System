package com.timetable_api.mapper;

import com.timetable_api.dto.response.SubjectResponse;
import com.timetable_api.entity.Subject;

public class SubjectMapper {

    private SubjectMapper() {
    }

    public static SubjectResponse toResponse(Subject subject) {

        return new SubjectResponse(
                subject.getId(),
                subject.getName(),
                subject.getCode(),
                subject.getWeeklyHours(),
                subject.getDepartment().getId(),
                subject.getDepartment().getName(),
                subject.getSubjectType() == null ? "THEORY" : subject.getSubjectType().name(),
                subject.getCredits(),
                subject.getSessionDurationPeriods() == null ? 1 : subject.getSessionDurationPeriods(),
                subject.getRequiredEquipment().stream().sorted().toList()
        );
    }
}