package com.timetable_api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "availability_submissions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_availability_submission_faculty_semester",
                columnNames = {"faculty_id", "semester_id"}),
        indexes = @Index(name = "idx_availability_submission_semester", columnList = "semester_id, status")
)
public class AvailabilitySubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AvailabilitySubmissionStatus status = AvailabilitySubmissionStatus.PENDING;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(length = 500)
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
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
    public AvailabilitySubmissionStatus getStatus() { return status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public String getRemarks() { return remarks; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public void setStatus(AvailabilitySubmissionStatus status) { this.status = status; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
