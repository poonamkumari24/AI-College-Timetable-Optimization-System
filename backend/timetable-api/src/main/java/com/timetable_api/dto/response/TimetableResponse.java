package com.timetable_api.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public class TimetableResponse {
    private final Long id;
    private final String academicYear;
    private final String semester;
    private final String name;
    private final String description;
    private final Long semesterId;
    private final Integer semesterNumber;
    private final Long programId;
    private final String programName;
    private final Long departmentId;
    private final String departmentName;
    private final List<Long> sectionIds;
    private final List<String> sectionNames;
    private final String scopeKey;
    private final String status;
    private final int versionNumber;
    private final Long previousTimetableId;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final LocalDateTime publishedAt;
    private final int entryCount;

    public TimetableResponse(
            Long id,
            String academicYear,
            String semester,
            String name,
            String description,
            Long semesterId,
            Integer semesterNumber,
            Long programId,
            String programName,
            Long departmentId,
            String departmentName,
            List<Long> sectionIds,
            List<String> sectionNames,
            String scopeKey,
            String status,
            int versionNumber,
            Long previousTimetableId,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            LocalDateTime publishedAt,
            int entryCount) {
        this.id = id;
        this.academicYear = academicYear;
        this.semester = semester;
        this.name = name;
        this.description = description;
        this.semesterId = semesterId;
        this.semesterNumber = semesterNumber;
        this.programId = programId;
        this.programName = programName;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.sectionIds = List.copyOf(sectionIds);
        this.sectionNames = List.copyOf(sectionNames);
        this.scopeKey = scopeKey;
        this.status = status;
        this.versionNumber = versionNumber;
        this.previousTimetableId = previousTimetableId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.publishedAt = publishedAt;
        this.entryCount = entryCount;
    }

    public Long getId() { return id; }
    public String getAcademicYear() { return academicYear; }
    public String getSemester() { return semester; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Long getSemesterId() { return semesterId; }
    public Integer getSemesterNumber() { return semesterNumber; }
    public Long getProgramId() { return programId; }
    public String getProgramName() { return programName; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public List<Long> getSectionIds() { return sectionIds; }
    public List<String> getSectionNames() { return sectionNames; }
    public String getScopeKey() { return scopeKey; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public Long getPreviousTimetableId() { return previousTimetableId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public int getEntryCount() { return entryCount; }
}
