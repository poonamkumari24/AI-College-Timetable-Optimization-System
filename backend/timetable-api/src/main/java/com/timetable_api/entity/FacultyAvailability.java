package com.timetable_api.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "faculty_availability", indexes = {
        @Index(name = "idx_faculty_availability_term_day", columnList = "faculty_id, semester_id, day_of_week")
})
public class FacultyAvailability {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;

    @Column(name = "day_of_week", nullable = false, length = 10)
    private String dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_type", nullable = false, length = 12)
    private FacultyAvailabilityType availabilityType;

    @Column(length = 500)
    private String note;

    @Column(name = "constraint_priority", nullable = false)
    private Integer constraintPriority = 5;

    @Column(name = "hard_constraint", nullable = false)
    private Boolean hardConstraint = false;

    @Column(name = "effective_start_date")
    private LocalDate effectiveStartDate;

    @Column(name = "effective_end_date")
    private LocalDate effectiveEndDate;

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

    public Long getId() { return id; }
    public Faculty getFaculty() { return faculty; }
    public Semester getSemester() { return semester; }
    public String getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public FacultyAvailabilityType getAvailabilityType() { return availabilityType; }
    public String getNote() { return note; }
    public Integer getConstraintPriority() { return constraintPriority == null ? 5 : constraintPriority; }
    public boolean isHardConstraint() { return Boolean.TRUE.equals(hardConstraint); }
    public LocalDate getEffectiveStartDate() { return effectiveStartDate; }
    public LocalDate getEffectiveEndDate() { return effectiveEndDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public void setAvailabilityType(FacultyAvailabilityType availabilityType) { this.availabilityType = availabilityType; }
    public void setNote(String note) { this.note = note; }
    public void setConstraintPriority(Integer constraintPriority) { this.constraintPriority = constraintPriority; }
    public void setHardConstraint(Boolean hardConstraint) { this.hardConstraint = hardConstraint; }
    public void setEffectiveStartDate(LocalDate effectiveStartDate) { this.effectiveStartDate = effectiveStartDate; }
    public void setEffectiveEndDate(LocalDate effectiveEndDate) { this.effectiveEndDate = effectiveEndDate; }
}
