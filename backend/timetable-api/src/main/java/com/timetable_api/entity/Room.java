package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @Column(unique = true, length = 50)
    private String code;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Boolean lab;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private RoomCategory category;

    @Column(length = 100)
    private String building;

    @Column(length = 50)
    private String floor;

    @Column(length = 50)
    private String wing;

    @Column(length = 255)
    private String description;

    @Column(name = "seating_type", length = 80)
    private String seatingType;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RoomStatus status = RoomStatus.ACTIVE;

    @Column(name = "maintenance_note", length = 500)
    private String maintenanceNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    private List<RoomEquipment> equipment = new ArrayList<>();

    public Room() {
    }

    public Long getId() {
        return id;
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

    public RoomCategory getCategory() {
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

    public RoomStatus getStatus() {
        return status;
    }

    public String getMaintenanceNote() {
        return maintenanceNote;
    }

    public Department getDepartment() {
        return department;
    }

    public List<RoomEquipment> getEquipment() {
        return equipment;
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

    public void setCategory(RoomCategory category) {
        this.category = category;
        if (category != null) {
            this.lab = category.isLab();
        }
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

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public void setMaintenanceNote(String maintenanceNote) {
        this.maintenanceNote = maintenanceNote;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }
}