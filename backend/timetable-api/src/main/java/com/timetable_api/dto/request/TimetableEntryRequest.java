package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotNull;

public class TimetableEntryRequest {
     @NotNull(message = "Timetable ID is required.")
    private Long timetableId;
     @NotNull(message = "Section ID is required.")
    private Long sectionId;
     @NotNull(message = "Subject ID is required.")
    private Long subjectId;
     @NotNull(message = "Faculty ID is required.")
    private Long facultyId;
     @NotNull(message = "Room ID is required.")
    private Long roomId;
     @NotNull(message = "Time Slot ID is required.")
    private Long timeSlotId;

    public TimetableEntryRequest() {
    }

    public Long getTimetableId() {
        return timetableId;
    }

    public void setTimetableId(Long timetableId) {
        this.timetableId = timetableId;
    }

    public Long getSectionId() {
        return sectionId;
    }

    public void setSectionId(Long sectionId) {
        this.sectionId = sectionId;
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(Long subjectId) {
        this.subjectId = subjectId;
    }

    public Long getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(Long facultyId) {
        this.facultyId = facultyId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public Long getTimeSlotId() {
        return timeSlotId;
    }

    public void setTimeSlotId(Long timeSlotId) {
        this.timeSlotId = timeSlotId;
    }
}
