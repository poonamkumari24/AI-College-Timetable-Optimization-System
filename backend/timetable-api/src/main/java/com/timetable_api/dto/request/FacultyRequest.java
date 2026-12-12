package com.timetable_api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.timetable_api.entity.FacultyStatus;
import java.time.LocalDate;

public class FacultyRequest {

    @NotBlank(message = "Faculty name is required.")
    @Size(max = 100, message = "Faculty name cannot exceed 100 characters.")
    private String name;

    @NotBlank(message = "Employee code is required.")
    @Size(max = 50, message = "Employee code cannot exceed 50 characters.")
    private String employeeCode;

    @NotBlank(message = "Email is required.")
    @Email(message = "Please provide a valid email address.")
    @Size(max = 150, message = "Email cannot exceed 150 characters.")
    private String email;

    @NotNull(message = "Department ID is required.")
    private Long departmentId;

    @Pattern(regexp = "^[+0-9() .-]{7,20}$", message = "Please provide a valid phone number.")
    private String phone;

    @Size(max = 80, message = "Designation cannot exceed 80 characters.")
    private String designation;

    @Size(max = 120, message = "Qualification cannot exceed 120 characters.")
    private String qualification;

    @Size(max = 150, message = "Specialization cannot exceed 150 characters.")
    private String specialization;

    @Size(max = 30, message = "Employment type cannot exceed 30 characters.")
    private String employmentType;

    private LocalDate joiningDate;

    @NotNull(message = "Maximum weekly hours is required.")
    @Min(value = 1, message = "Maximum weekly hours must be at least 1.")
    @Max(value = 60, message = "Maximum weekly hours cannot exceed 60.")
    private Integer maxWeeklyHours = 16;

    private FacultyStatus status = FacultyStatus.ACTIVE;

    public FacultyRequest() {
    }

    public String getName() {
        return name;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmail() {
        return email;
    }

    public Long getDepartmentId() {
        return departmentId;
    }
    public String getPhone() { return phone; }
    public String getDesignation() { return designation; }
    public String getQualification() { return qualification; }
    public String getSpecialization() { return specialization; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public Integer getMaxWeeklyHours() { return maxWeeklyHours; }
    public FacultyStatus getStatus() { return status == null ? FacultyStatus.ACTIVE : status; }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
    public void setPhone(String phone) { this.phone = phone; }
    public void setDesignation(String designation) { this.designation = designation; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public void setMaxWeeklyHours(Integer maxWeeklyHours) { this.maxWeeklyHours = maxWeeklyHours; }
    public void setStatus(FacultyStatus status) { this.status = status; }
}
