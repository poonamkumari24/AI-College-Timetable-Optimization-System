package com.timetable_api.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "timetable_entries",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"timetable_id", "section_id", "time_slot_id"}
        )
    }
)
public class TimetableEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "timetable_id", nullable = false)
    private Timetable timetable;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Column(name = "duration_periods")
    private Integer durationPeriods = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", length = 30)
    private SubjectType sessionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_source", length = 20)
    private AssignmentSource assignmentSource;

    @Column
    private Boolean locked = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public TimetableEntry() {
    }

    public Long getId() {
        return id;
    }

    public Timetable getTimetable() {
        return timetable;
    }

    public Section getSection() {
        return section;
    }

    public Subject getSubject() {
        return subject;
    }

    public Faculty getFaculty() {
        return faculty;
    }

    public Room getRoom() {
        return room;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }
    public int getDurationPeriods() { return durationPeriods == null ? 1 : durationPeriods; }
    public SubjectType getSessionType() {
        return sessionType == null && subject != null ? subject.getSubjectType() : sessionType;
    }
    public AssignmentSource getAssignmentSource() {
        return assignmentSource == null ? AssignmentSource.LEGACY : assignmentSource;
    }
    public boolean isLocked() { return Boolean.TRUE.equals(locked); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTimetable(Timetable timetable) {
        this.timetable = timetable;
    }

    public void setSection(Section section) {
        this.section = section;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public void setFaculty(Faculty faculty) {
        this.faculty = faculty;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public void setTimeSlot(TimeSlot timeSlot) {
        this.timeSlot = timeSlot;
    }
    public void setDurationPeriods(Integer durationPeriods) { this.durationPeriods = durationPeriods; }
    public void setSessionType(SubjectType sessionType) { this.sessionType = sessionType; }
    public void setAssignmentSource(AssignmentSource assignmentSource) { this.assignmentSource = assignmentSource; }
    public void setLocked(Boolean locked) { this.locked = locked; }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (durationPeriods == null) durationPeriods = 1;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}