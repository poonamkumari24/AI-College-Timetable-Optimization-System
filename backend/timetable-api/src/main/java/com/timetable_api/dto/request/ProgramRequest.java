
package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProgramRequest {

    @NotBlank(message = "Program name is required.")
    @Size(max = 100, message = "Program name cannot exceed 100 characters.")
    private String name;

    @NotBlank(message = "Program code is required.")
    @Size(max = 20, message = "Program code cannot exceed 20 characters.")
    private String code;

    @NotNull(message = "Department ID is required.")
    private Long departmentId;

    @Size(max = 100, message = "Regulation cannot exceed 100 characters.")
    private String regulation;

    public ProgramRequest() {
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public Long getDepartmentId() {
        return departmentId;
    }
    public String getRegulation() { return regulation; }

    public void setName(String name) {
        this.name = name;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
    public void setRegulation(String regulation) { this.regulation = regulation; }
}
