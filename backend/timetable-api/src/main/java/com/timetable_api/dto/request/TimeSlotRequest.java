package com.timetable_api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TimeSlotRequest {
    @NotBlank(message = "Day of week is required.")
    @Size(max = 100, message = "Day of week cannot exceed 100 characters.")
    private String dayOfWeek;
     @NotNull(message = "Period number is required.")
     @Min(value = 1, message = "Period number must be at least 1.")
    private Integer periodNumber;
     @NotBlank(message = "Start time is required.")
    @Size(max = 100, message = "Start time cannot exceed 100 characters.")
    private String startTime;
     @NotBlank(message = "End time is required.")
    @Size(max = 100, message = "End time cannot exceed 100 characters.")
    private String endTime;

    public TimeSlotRequest() {
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public Integer getPeriodNumber() {
        return periodNumber;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public void setPeriodNumber(Integer periodNumber) {
        this.periodNumber = periodNumber;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }
}