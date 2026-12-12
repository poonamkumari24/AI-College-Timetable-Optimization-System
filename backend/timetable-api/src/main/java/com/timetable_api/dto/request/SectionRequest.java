package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;

public class SectionRequest {
     @NotBlank(message = "Name is required.")
    @Size(max = 100, message = "Name cannot exceed 100 characters.")
    private String name;
    
     @NotNull(message = "Semester ID is required.")
    private Long semesterId;
    @Min(0)
    private Integer studentCount = 0;

    public SectionRequest() {
    }

    public String getName() {
        return name;
    }

    public Long getSemesterId() {
        return semesterId;
    }
    public Integer getStudentCount() { return studentCount; }

    public void setName(String name) {
        this.name = name;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }
}