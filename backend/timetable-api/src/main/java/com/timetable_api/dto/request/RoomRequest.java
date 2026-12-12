package com.timetable_api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RoomRequest {
    @NotBlank(message = "Name is required.")
    @Size(max = 100, message = "Name cannot exceed 100 characters.")
    private String name;

    @Size(max = 50, message = "Code cannot exceed 50 characters.")
    private String code;

    @NotNull(message = "Capacity is required.")
    @Min(value = 1, message = "Capacity must be at least 1.")
    private Integer capacity;

    private Boolean lab;

    private Long departmentId;

    @Size(max = 30, message = "Category cannot exceed 30 characters.")
    private String category;

    @Size(max = 100, message = "Building cannot exceed 100 characters.")
    private String building;

    @Size(max = 50, message = "Floor cannot exceed 50 characters.")
    private String floor;

    @Size(max = 50, message = "Wing cannot exceed 50 characters.")
    private String wing;

    @Size(max = 255, message = "Description cannot exceed 255 characters.")
    private String description;

    @Size(max = 80, message = "Seating type cannot exceed 80 characters.")
    private String seatingType;

    @Size(max = 20, message = "Status cannot exceed 20 characters.")
    private String status;

    @Size(max = 500, message = "Maintenance note cannot exceed 500 characters.")
    private String maintenanceNote;

    public RoomRequest() {
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public Boolean getLab() {
        return lab;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public String getCategory() {
        return category;
    }

    public String getBuilding() {
        return building;
    }

    public String getFloor() {
        return floor;
    }

    public String getWing() {
        return wing;
    }

    public String getDescription() {
        return description;
    }

    public String getSeatingType() {
        return seatingType;
    }

    public String getStatus() {
        return status;
    }

    public String getMaintenanceNote() {
        return maintenanceNote;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public void setLab(Boolean lab) {
        this.lab = lab;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public void setFloor(String floor) {
        this.floor = floor;
    }

    public void setWing(String wing) {
        this.wing = wing;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setSeatingType(String seatingType) {
        this.seatingType = seatingType;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setMaintenanceNote(String maintenanceNote) {
        this.maintenanceNote = maintenanceNote;
    }
}