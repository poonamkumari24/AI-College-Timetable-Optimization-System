package com.timetable_api.dto.response;

public class FacilityUtilizationResponse {
    private Long roomId;
    private double bookedHours;
    private double availableHours;
    private double utilizationPercent;
    private long allocatedCourses;

    public FacilityUtilizationResponse(
            Long roomId,
            double bookedHours,
            double availableHours,
            double utilizationPercent,
            long allocatedCourses) {
        this.roomId = roomId;
        this.bookedHours = bookedHours;
        this.availableHours = availableHours;
        this.utilizationPercent = utilizationPercent;
        this.allocatedCourses = allocatedCourses;
    }

    public Long getRoomId() { return roomId; }
    public double getBookedHours() { return bookedHours; }
    public double getAvailableHours() { return availableHours; }
    public double getUtilizationPercent() { return utilizationPercent; }
    public long getAllocatedCourses() { return allocatedCourses; }
}
