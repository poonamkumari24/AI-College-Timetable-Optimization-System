package com.timetable_api.dto.response;

import com.timetable_api.entity.FacultyStatus;
import java.time.LocalDate;

public class FacultyResponse {

    private Long id;
    private String name;
    private String employeeCode;
    private String email;
    private Long departmentId;
    private String departmentName;
    private String phone;
    private String designation;
    private String qualification;
    private String specialization;
    private String employmentType;
    private LocalDate joiningDate;
    private Integer maxWeeklyHours;
    private FacultyStatus status;
    private double weeklyScheduledHours;

    public FacultyResponse() {
    }

    public FacultyResponse(
            Long id,
            String name,
            String employeeCode,
            String email,
            Long departmentId,
            String departmentName,
            String phone,
            String designation,
            String qualification,
            String specialization,
            String employmentType,
            LocalDate joiningDate,
            Integer maxWeeklyHours,
            FacultyStatus status,
            double weeklyScheduledHours) {

        this.id = id;
        this.name = name;
        this.employeeCode = employeeCode;
        this.email = email;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.phone = phone;
        this.designation = designation;
        this.qualification = qualification;
        this.specialization = specialization;
        this.employmentType = employmentType;
        this.joiningDate = joiningDate;
        this.maxWeeklyHours = maxWeeklyHours;
        this.status = status;
        this.weeklyScheduledHours = weeklyScheduledHours;
    }

    public Long getId() {
        return id;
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

    public String getDepartmentName() {
        return departmentName;
    }
    public String getPhone() { return phone; }
    public String getDesignation() { return designation; }
    public String getQualification() { return qualification; }
    public String getSpecialization() { return specialization; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public Integer getMaxWeeklyHours() { return maxWeeklyHours; }
    public FacultyStatus getStatus() { return status; }
    public double getWeeklyScheduledHours() { return weeklyScheduledHours; }

    public void setId(Long id) {
        this.id = id;
    }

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

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }
    public void setPhone(String phone) { this.phone = phone; }
    public void setDesignation(String designation) { this.designation = designation; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public void setMaxWeeklyHours(Integer maxWeeklyHours) { this.maxWeeklyHours = maxWeeklyHours; }
    public void setStatus(FacultyStatus status) { this.status = status; }
    public void setWeeklyScheduledHours(double weeklyScheduledHours) { this.weeklyScheduledHours = weeklyScheduledHours; }
}