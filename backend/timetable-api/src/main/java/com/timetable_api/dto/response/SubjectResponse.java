package com.timetable_api.dto.response;

import java.util.List;

public class SubjectResponse {

    private Long id;
    private String name;
    private String code;
    private Integer weeklyHours;
    private Long departmentId;
    private String departmentName;
    private String subjectType;
    private Integer credits;
    private Integer sessionDurationPeriods;
    private List<String> requiredEquipment;

    public SubjectResponse() {
    }

    public SubjectResponse(
            Long id,
            String name,
            String code,
            Integer weeklyHours,
            Long departmentId,
            String departmentName,
            String subjectType,
            Integer credits,
            Integer sessionDurationPeriods,
            List<String> requiredEquipment) {

        this.id = id;
        this.name = name;
        this.code = code;
        this.weeklyHours = weeklyHours;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.subjectType = subjectType;
        this.credits = credits;
        this.sessionDurationPeriods = sessionDurationPeriods;
        this.requiredEquipment = requiredEquipment;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public Integer getWeeklyHours() {
        return weeklyHours;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setWeeklyHours(Integer weeklyHours) {
        this.weeklyHours = weeklyHours;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }
    public String getSubjectType() { return subjectType; }
    public Integer getCredits() { return credits; }
    public Integer getSessionDurationPeriods() { return sessionDurationPeriods; }
    public List<String> getRequiredEquipment() { return requiredEquipment == null ? List.of() : List.copyOf(requiredEquipment); }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
    public void setCredits(Integer credits) { this.credits = credits; }
    public void setSessionDurationPeriods(Integer sessionDurationPeriods) { this.sessionDurationPeriods = sessionDurationPeriods; }
    public void setRequiredEquipment(List<String> requiredEquipment) { this.requiredEquipment = requiredEquipment; }
}