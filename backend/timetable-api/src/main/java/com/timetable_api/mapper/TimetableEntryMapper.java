package com.timetable_api.mapper;

import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimeSlot;
import java.util.List;

public class TimetableEntryMapper {

    private TimetableEntryMapper() {
    }

    public static TimetableEntryResponse toResponse(
            TimetableEntry entry
    ) {
        return toResponse(entry, List.of());
    }

    public static TimetableEntryResponse toResponse(
            TimetableEntry entry,
            List<TimeSlot> timeSlots
    ) {
        int lastPeriod = entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods() - 1;
        String endTime = timeSlots.stream()
                .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())
                        && slot.getPeriodNumber() == lastPeriod)
                .map(TimeSlot::getEndTime)
                .findFirst()
                .orElse(entry.getTimeSlot().getEndTime());
        return new TimetableEntryResponse(
                entry.getId(),

                entry.getTimetable().getId(),

                entry.getSection().getId(),
                entry.getSection().getName(),

                entry.getSubject().getId(),
                entry.getSubject().getCode(),
                entry.getSubject().getName(),
                entry.getSection().getStudentCount(),

                entry.getFaculty().getId(),
                entry.getFaculty().getName(),

                entry.getRoom().getId(),
                entry.getRoom().getName(),

                entry.getTimeSlot().getId(),
                entry.getTimeSlot().getDayOfWeek(),
                entry.getTimeSlot().getPeriodNumber(),
                entry.getTimeSlot().getStartTime(),
                endTime,
                entry.getDurationPeriods(),
                entry.getSessionType() == null ? null : entry.getSessionType().name(),
                entry.getAssignmentSource().name(),
                entry.isLocked(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }
}