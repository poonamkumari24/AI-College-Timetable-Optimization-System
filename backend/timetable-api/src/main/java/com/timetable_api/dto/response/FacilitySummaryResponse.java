package com.timetable_api.dto.response;

public class FacilitySummaryResponse {
    private long totalFacilities;
    private long classrooms;
    private long computerLabs;
    private long scienceLabs;
    private long auditoriums;
    private long otherFacilities;
    private double averageUtilization;
    private long activeCapacity;
    private long underMaintenance;
    private long equipmentReady;
    private long totalEquipment;

    public FacilitySummaryResponse(
            long totalFacilities,
            long classrooms,
            long computerLabs,
            long scienceLabs,
            long auditoriums,
            long otherFacilities,
            double averageUtilization,
            long activeCapacity,
            long underMaintenance,
            long equipmentReady,
            long totalEquipment) {
        this.totalFacilities = totalFacilities;
        this.classrooms = classrooms;
        this.computerLabs = computerLabs;
        this.scienceLabs = scienceLabs;
        this.auditoriums = auditoriums;
        this.otherFacilities = otherFacilities;
        this.averageUtilization = averageUtilization;
        this.activeCapacity = activeCapacity;
        this.underMaintenance = underMaintenance;
        this.equipmentReady = equipmentReady;
        this.totalEquipment = totalEquipment;
    }

    public long getTotalFacilities() { return totalFacilities; }
    public long getClassrooms() { return classrooms; }
    public long getComputerLabs() { return computerLabs; }
    public long getScienceLabs() { return scienceLabs; }
    public long getAuditoriums() { return auditoriums; }
    public long getOtherFacilities() { return otherFacilities; }
    public double getAverageUtilization() { return averageUtilization; }
    public long getActiveCapacity() { return activeCapacity; }
    public long getUnderMaintenance() { return underMaintenance; }
    public long getEquipmentReady() { return equipmentReady; }
    public long getTotalEquipment() { return totalEquipment; }
}
