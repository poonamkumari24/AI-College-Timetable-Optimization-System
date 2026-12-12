package com.timetable_api.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "facility_blackouts", indexes = {
        @Index(name = "idx_facility_blackout_room_dates", columnList = "room_id, start_date, end_date")
})
public class FacilityBlackout {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;

    @Enumerated(EnumType.STRING)
    @Column(name = "blackout_type", nullable = false, length = 24)
    private FacilityBlackoutType blackoutType;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "day_of_week", length = 10)
    private String dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "recurring_weekly", nullable = false)
    private Boolean recurringWeekly = false;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(length = 500)
    private String reason;

    @Column(name = "maintenance_details", length = 500)
    private String maintenanceDetails;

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
    public Room getRoom() { return room; }
    public Semester getSemester() { return semester; }
    public FacilityBlackoutType getBlackoutType() { return blackoutType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public boolean isRecurringWeekly() { return Boolean.TRUE.equals(recurringWeekly); }
    public boolean isActive() { return Boolean.TRUE.equals(active); }
    public String getReason() { return reason; }
    public String getMaintenanceDetails() { return maintenanceDetails; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setRoom(Room room) { this.room = room; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public void setBlackoutType(FacilityBlackoutType blackoutType) { this.blackoutType = blackoutType; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public void setRecurringWeekly(Boolean recurringWeekly) { this.recurringWeekly = recurringWeekly; }
    public void setActive(Boolean active) { this.active = active; }
    public void setReason(String reason) { this.reason = reason; }
    public void setMaintenanceDetails(String maintenanceDetails) { this.maintenanceDetails = maintenanceDetails; }
}
