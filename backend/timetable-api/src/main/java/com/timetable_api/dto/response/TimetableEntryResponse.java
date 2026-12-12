package com.timetable_api.dto.response;

import java.time.LocalDateTime;

public class TimetableEntryResponse {

    private Long id;
    private Long timetableId;
    private Long sectionId;
    private String sectionName;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer studentCount;
    private Long facultyId;
    private String facultyName;
    private Long roomId;
    private String roomName;
    private Long timeSlotId;
    private String dayOfWeek;
    private Integer periodNumber;
    private String startTime;
    private String endTime;
    private Integer durationPeriods;
    private String sessionType;
    private String assignmentSource;
    private boolean locked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TimetableEntryResponse(
            Long id,
            Long timetableId,
            Long sectionId,
            String sectionName,
            Long subjectId,
            String subjectCode,
            String subjectName,
            Integer studentCount,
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
            String sessionType,
            String assignmentSource,
            boolean locked,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.timetableId = timetableId;
        this.sectionId = sectionId;
        this.sectionName = sectionName;
        this.subjectId = subjectId;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.studentCount = studentCount;
        this.facultyId = facultyId;
        this.facultyName = facultyName;
        this.roomId = roomId;
        this.roomName = roomName;
        this.timeSlotId = timeSlotId;
        this.dayOfWeek = dayOfWeek;
        this.periodNumber = periodNumber;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationPeriods = durationPeriods;
        this.sessionType = sessionType;
        this.assignmentSource = assignmentSource;
        this.locked = locked;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public Long getTimetableId() { return timetableId; }
    public Long getSectionId() { return sectionId; }
    public String getSectionName() { return sectionName; }
    public Long getSubjectId() { return subjectId; }
    public String getSubjectCode() { return subjectCode; }
    public String getSubjectName() { return subjectName; }
    public Integer getStudentCount() { return studentCount; }
    public Long getFacultyId() { return facultyId; }
    public String getFacultyName() { return facultyName; }
    public Long getRoomId() { return roomId; }
    public String getRoomName() { return roomName; }
    public Long getTimeSlotId() { return timeSlotId; }
    public String getDayOfWeek() { return dayOfWeek; }
    public Integer getPeriodNumber() { return periodNumber; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public Integer getDurationPeriods() { return durationPeriods; }
    public String getSessionType() { return sessionType; }
    public String getAssignmentSource() { return assignmentSource; }
    public boolean isLocked() { return locked; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
