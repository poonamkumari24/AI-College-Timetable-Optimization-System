package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "weekly_hours", nullable = false)
    private Integer weeklyHours;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", length = 30)
    private SubjectType subjectType = SubjectType.THEORY;

    @Column
    private Integer credits;

    @Column(name = "session_duration_periods")
    private Integer sessionDurationPeriods = 1;

    @ElementCollection
    @CollectionTable(name = "subject_required_equipment", joinColumns = @JoinColumn(name = "subject_id"))
    @Column(name = "equipment_name", nullable = false, length = 120)
    private Set<String> requiredEquipment = new LinkedHashSet<>();

    public Subject() {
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

    public Integer getWeeklyHours() {
        return weeklyHours;
    }

    public Department getDepartment() {
        return department;
    }
    public SubjectType getSubjectType() { return subjectType; }
    public Integer getCredits() { return credits; }
    public Integer getSessionDurationPeriods() { return sessionDurationPeriods; }
    public Set<String> getRequiredEquipment() {
        return requiredEquipment == null ? Set.of() : Set.copyOf(requiredEquipment);
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setWeeklyHours(Integer weeklyHours) {
        this.weeklyHours = weeklyHours;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }
    public void setSubjectType(SubjectType subjectType) { this.subjectType = subjectType; }
    public void setCredits(Integer credits) { this.credits = credits; }
    public void setSessionDurationPeriods(Integer sessionDurationPeriods) { this.sessionDurationPeriods = sessionDurationPeriods; }
    public void setRequiredEquipment(Set<String> requiredEquipment) {
        this.requiredEquipment = requiredEquipment == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(requiredEquipment);
    }
}