package com.timetable_api.dto.response;

public class SectionSubjectResponse {
    private Long id;
    private Long sectionId;
    private String sectionName;
    private Long semesterId;
    private Integer semesterNumber;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer weeklyPeriods;

    public SectionSubjectResponse(Long id, Long sectionId, String sectionName,
                                  Long semesterId, Integer semesterNumber,
                                  Long subjectId, String subjectCode,
                                  String subjectName, Integer weeklyPeriods) {
        this.id = id;
        this.sectionId = sectionId;
        this.sectionName = sectionName;
        this.semesterId = semesterId;
        this.semesterNumber = semesterNumber;
        this.subjectId = subjectId;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.weeklyPeriods = weeklyPeriods;
    }

    public Long getId() { return id; }
    public Long getSectionId() { return sectionId; }
    public String getSectionName() { return sectionName; }
    public Long getSemesterId() { return semesterId; }
    public Integer getSemesterNumber() { return semesterNumber; }
    public Long getSubjectId() { return subjectId; }
    public String getSubjectCode() { return subjectCode; }
    public String getSubjectName() { return subjectName; }
    public Integer getWeeklyPeriods() { return weeklyPeriods; }
}
