package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class GenerateTimetableRequest {
    @NotBlank
    private String academicYear;
    @NotNull
    private Long semesterId;
    @NotEmpty
    private List<Long> sectionIds;

    public String getAcademicYear() { return academicYear; }
    public Long getSemesterId() { return semesterId; }
    public List<Long> getSectionIds() { return sectionIds; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public void setSectionIds(List<Long> sectionIds) { this.sectionIds = sectionIds; }
}
