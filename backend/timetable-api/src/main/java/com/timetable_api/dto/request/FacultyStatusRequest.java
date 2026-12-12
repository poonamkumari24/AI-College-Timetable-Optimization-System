package com.timetable_api.dto.request;

import com.timetable_api.entity.FacultyStatus;
import jakarta.validation.constraints.NotNull;

public class FacultyStatusRequest {
    @NotNull
    private FacultyStatus status;

    public FacultyStatus getStatus() { return status; }
    public void setStatus(FacultyStatus status) { this.status = status; }
}
