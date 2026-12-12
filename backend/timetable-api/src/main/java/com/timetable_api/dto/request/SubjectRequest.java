package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.timetable_api.entity.SubjectType;
import jakarta.validation.constraints.Min;
import java.util.ArrayList;
import java.util.List;

public class SubjectRequest {
     @NotBlank(message = "Name is required.")
    @Size(max = 100, message = "Name cannot exceed 100 characters.")
    private String name;
     @NotBlank(message = "Code is required.")
    @Size(max = 10, message = "Code cannot exceed 10 characters.")
    private String code;
    @NotNull(message = "Weekly hours is required.")
    @Min(1)
    private Integer weeklyHours;
    @NotNull(message = "Department ID is required.")
    private Long departmentId;
    private SubjectType subjectType = SubjectType.THEORY;
    @Min(1) private Integer credits;
    @Min(1) private Integer sessionDurationPeriods = 1;
    @Size(max = 20)
    private List<@NotBlank @Size(max = 120) String> requiredEquipment = new ArrayList<>();

    public SubjectRequest() {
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
    public SubjectType getSubjectType() { return subjectType; }
    public Integer getCredits() { return credits; }
    public Integer getSessionDurationPeriods() { return sessionDurationPeriods; }
    public List<String> getRequiredEquipment() { return requiredEquipment == null ? List.of() : requiredEquipment; }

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
    public void setSubjectType(SubjectType subjectType) { this.subjectType = subjectType; }
    public void setCredits(Integer credits) { this.credits = credits; }
    public void setSessionDurationPeriods(Integer sessionDurationPeriods) { this.sessionDurationPeriods = sessionDurationPeriods; }
    public void setRequiredEquipment(List<String> requiredEquipment) { this.requiredEquipment = requiredEquipment; }
}