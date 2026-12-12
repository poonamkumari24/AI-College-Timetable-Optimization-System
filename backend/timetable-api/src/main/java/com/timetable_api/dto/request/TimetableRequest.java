package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TimetableRequest {
     @NotBlank(message = "Academic year is required.")
    @Size(max = 100, message = "Academic year cannot exceed 100 characters.")
    private String academicYear;
     @NotBlank(message = "Semester is required.")
    @Size(max = 100, message = "Semester cannot exceed 100 characters.")
    private String semester;

    public TimetableRequest() {
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String semester) {
        this.semester = semester;
    }
}
