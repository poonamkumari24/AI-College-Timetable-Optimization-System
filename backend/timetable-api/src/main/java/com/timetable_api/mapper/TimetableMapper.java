package com.timetable_api.mapper;

import com.timetable_api.dto.response.TimetableResponse;
import com.timetable_api.entity.Section;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TimetableMapper {

    private TimetableMapper() {
    }

    public static TimetableResponse toResponse(Timetable timetable) {
        Map<Long, String> sections = new LinkedHashMap<>();
        for (Section section : timetable.getSections()) {
            sections.put(section.getId(), section.getName());
        }
        for (TimetableEntry entry : timetable.getEntries()) {
            sections.putIfAbsent(entry.getSection().getId(), entry.getSection().getName());
        }

        Long semesterId = null;
        Integer semesterNumber = null;
        Long programId = null;
        String programName = null;
        Long departmentId = null;
        String departmentName = null;
        Semester semester = timetable.getAcademicTerm();
        if (semester == null && !sections.isEmpty()) {
            semester = timetable.getSections().stream().findFirst()
                    .map(Section::getSemester)
                    .orElseGet(() -> timetable.getEntries().stream()
                            .findFirst()
                            .map(entry -> entry.getSection().getSemester())
                            .orElse(null));
        }
        if (semester != null) {
            semesterId = semester.getId();
            semesterNumber = semester.getSemesterNumber();
            if (semester.getProgram() != null) {
                var program = semester.getProgram();
                programId = program.getId();
                programName = program.getName();
                if (program.getDepartment() != null) {
                    departmentId = program.getDepartment().getId();
                    departmentName = program.getDepartment().getName();
                }
            }
        }

        return new TimetableResponse(
                timetable.getId(),
                timetable.getAcademicYear(),
                timetable.getSemester(),
                timetable.getName(),
                timetable.getDescription(),
                semesterId,
                semesterNumber,
                programId,
                programName,
                departmentId,
                departmentName,
                List.copyOf(sections.keySet()),
                List.copyOf(sections.values()),
                timetable.getScopeKey(),
                timetable.getStatus() == null
                        ? TimetableStatus.PUBLISHED.name()
                        : timetable.getStatus().name(),
                timetable.getVersionNumber(),
                timetable.getPreviousVersion() == null ? null : timetable.getPreviousVersion().getId(),
                timetable.getCreatedAt(),
                timetable.getUpdatedAt(),
                timetable.getPublishedAt(),
                timetable.getEntries().size()
        );
    }
}