package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "schedule_draft_assignments", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_draft_requirement_unit",
                columnNames = {"draft_id", "section_subject_id", "unit_index"})
})
public class DraftAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "draft_id", nullable = false)
    private ScheduleDraft draft;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_subject_id", nullable = false)
    private SectionSubject requirement;

    @Column(name = "unit_index", nullable = false)
    private Integer unitIndex;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Column(name = "duration_periods", nullable = false)
    private Integer durationPeriods;

    @Column(nullable = false)
    private Boolean locked = false;

    @Column(name = "placement_source", nullable = false, length = 24)
    private String placementSource = "MANUAL";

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
    public ScheduleDraft getDraft() { return draft; }
    public SectionSubject getRequirement() { return requirement; }
    public Integer getUnitIndex() { return unitIndex; }
    public Faculty getFaculty() { return faculty; }
    public Room getRoom() { return room; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public Integer getDurationPeriods() { return durationPeriods; }
    public boolean isLocked() { return Boolean.TRUE.equals(locked); }
    public String getPlacementSource() { return placementSource; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setDraft(ScheduleDraft draft) { this.draft = draft; }
    public void setRequirement(SectionSubject requirement) { this.requirement = requirement; }
    public void setUnitIndex(Integer unitIndex) { this.unitIndex = unitIndex; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public void setRoom(Room room) { this.room = room; }
    public void setTimeSlot(TimeSlot timeSlot) { this.timeSlot = timeSlot; }
    public void setDurationPeriods(Integer durationPeriods) { this.durationPeriods = durationPeriods; }
    public void setLocked(Boolean locked) { this.locked = locked; }
    public void setPlacementSource(String placementSource) { this.placementSource = placementSource; }
}
