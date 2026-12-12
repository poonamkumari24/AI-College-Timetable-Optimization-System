package com.timetable_api.dto.response;

import java.util.List;

public class RoomResponse {

    private Long id;
    private String code;
    private String name;
    private Integer capacity;
    private Boolean lab;
    private String category;
    private String building;
    private String floor;
    private String wing;
    private String description;
    private String seatingType;
    private String status;
    private String maintenanceNote;
    private double weeklyBookedHours;
    private double weeklyUtilization;
    private List<String> allocatedCourses;
    private Long departmentId;
    private String departmentName;
    private List<RoomEquipmentResponse> equipment;

    public RoomResponse(
            Long id,
            String code,
            String name,
            Integer capacity,
            Boolean lab,
            String category,
            String building,
            String floor,
            String wing,
            String description,
            String seatingType,
            String status,
            String maintenanceNote,
            double weeklyBookedHours,
            double weeklyUtilization,
            List<String> allocatedCourses,
            Long departmentId,
            String departmentName,
            List<RoomEquipmentResponse> equipment) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.capacity = capacity;
        this.lab = lab;
        this.category = category;
        this.building = building;
        this.floor = floor;
        this.wing = wing;
        this.description = description;
        this.seatingType = seatingType;
        this.status = status;
        this.maintenanceNote = maintenanceNote;
        this.weeklyBookedHours = weeklyBookedHours;
        this.weeklyUtilization = weeklyUtilization;
        this.allocatedCourses = allocatedCourses;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.equipment = equipment;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public Integer getCapacity() { return capacity; }
    public Boolean getLab() { return lab; }
    public String getCategory() { return category; }
    public String getBuilding() { return building; }
    public String getFloor() { return floor; }
    public String getWing() { return wing; }
    public String getDescription() { return description; }
    public String getSeatingType() { return seatingType; }
    public String getStatus() { return status; }
    public String getMaintenanceNote() { return maintenanceNote; }
    public double getWeeklyBookedHours() { return weeklyBookedHours; }
    public double getWeeklyUtilization() { return weeklyUtilization; }
    public List<String> getAllocatedCourses() { return allocatedCourses; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public List<RoomEquipmentResponse> getEquipment() { return equipment; }

    public void setWeeklyBookedHours(double weeklyBookedHours) { this.weeklyBookedHours = weeklyBookedHours; }
    public void setWeeklyUtilization(double weeklyUtilization) { this.weeklyUtilization = weeklyUtilization; }
    public void setAllocatedCourses(List<String> allocatedCourses) { this.allocatedCourses = allocatedCourses; }
}
