package com.timetable_api.dto.response;

public class SectionResponse {

    private Long id;
    private String name;
    private Long semesterId;
    private Integer semesterNumber;
    private Integer studentCount;

    public SectionResponse() {
    }

    public SectionResponse(
            Long id,
            String name,
            Long semesterId,
            Integer semesterNumber,
            Integer studentCount) {

        this.id = id;
        this.name = name;
        this.semesterId = semesterId;
        this.semesterNumber = semesterNumber;
        this.studentCount = studentCount;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }
    public Integer getStudentCount() { return studentCount; }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }
}