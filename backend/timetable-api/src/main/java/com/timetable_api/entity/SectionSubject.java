package com.timetable_api.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "section_subjects", uniqueConstraints = @UniqueConstraint(columnNames = {"section_id", "subject_id"}))
public class SectionSubject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "weekly_periods", nullable = false)
    private Integer weeklyPeriods;

    public Long getId() { return id; }
    public Section getSection() { return section; }
    public Subject getSubject() { return subject; }
    public Integer getWeeklyPeriods() { return weeklyPeriods; }
    public void setSection(Section section) { this.section = section; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public void setWeeklyPeriods(Integer weeklyPeriods) { this.weeklyPeriods = weeklyPeriods; }
}
