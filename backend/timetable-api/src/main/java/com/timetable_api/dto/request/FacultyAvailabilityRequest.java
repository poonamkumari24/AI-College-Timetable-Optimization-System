package com.timetable_api.dto.request;

import com.timetable_api.entity.FacultyAvailabilityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public class FacultyAvailabilityRequest {
    private Long id;

    @NotBlank
    @Pattern(regexp = "MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY")
    private String dayOfWeek;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    @NotNull
    private FacultyAvailabilityType availabilityType;

    @Size(max = 500)
    private String note;

    private Long semesterId;
    private Integer constraintPriority = 5;
    private Boolean hardConstraint;
    private LocalDate effectiveStartDate;
    private LocalDate effectiveEndDate;

    public String getDayOfWeek() { return dayOfWeek; }
    public Long getId() { return id; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public FacultyAvailabilityType getAvailabilityType() { return availabilityType; }
    public String getNote() { return note; }
    public Long getSemesterId() { return semesterId; }
    public Integer getConstraintPriority() { return constraintPriority; }
    public Boolean getHardConstraint() { return hardConstraint; }
    public LocalDate getEffectiveStartDate() { return effectiveStartDate; }
    public LocalDate getEffectiveEndDate() { return effectiveEndDate; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public void setId(Long id) { this.id = id; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public void setAvailabilityType(FacultyAvailabilityType availabilityType) { this.availabilityType = availabilityType; }
    public void setNote(String note) { this.note = note; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public void setConstraintPriority(Integer constraintPriority) { this.constraintPriority = constraintPriority; }
    public void setHardConstraint(Boolean hardConstraint) { this.hardConstraint = hardConstraint; }
    public void setEffectiveStartDate(LocalDate effectiveStartDate) { this.effectiveStartDate = effectiveStartDate; }
    public void setEffectiveEndDate(LocalDate effectiveEndDate) { this.effectiveEndDate = effectiveEndDate; }
}
