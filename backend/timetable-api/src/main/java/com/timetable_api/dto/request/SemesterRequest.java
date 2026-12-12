package com.timetable_api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class SemesterRequest {
    
    @NotNull(message = "Semester number is required.")
    @Min(value = 1, message = "Semester number must be at least 1.")
    private Integer semesterNumber;
    @NotNull(message = "Program ID is required.")
    private Long programId;

    public SemesterRequest() {
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public Long getProgramId() {
        return programId;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }

    public void setProgramId(Long programId) {
        this.programId = programId;
    }
}