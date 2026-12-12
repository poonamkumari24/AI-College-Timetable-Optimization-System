package com.timetable_api.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "faculty")
public class Faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String employeeCode;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(length = 20)
    private String phone;

    @Column(length = 80)
    private String designation;

    @Column(length = 120)
    private String qualification;

    @Column(length = 150)
    private String specialization;

    @Column(name = "employment_type", length = 30)
    private String employmentType;

    @Column(name = "joining_date")
    private LocalDate joiningDate;

    @Column(name = "max_weekly_hours")
    private Integer maxWeeklyHours = 16;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private FacultyStatus status = FacultyStatus.ACTIVE;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Faculty() {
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

    public Department getDepartment() {
        return department;
    }

    public String getPhone() { return phone; }
    public String getDesignation() { return designation; }
    public String getQualification() { return qualification; }
    public String getSpecialization() { return specialization; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public Integer getMaxWeeklyHours() { return maxWeeklyHours == null ? 16 : maxWeeklyHours; }
    public FacultyStatus getStatus() { return status == null ? FacultyStatus.ACTIVE : status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setDepartment(Department department) {
        this.department = department;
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