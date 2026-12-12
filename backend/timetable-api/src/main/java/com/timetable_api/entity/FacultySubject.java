package com.timetable_api.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "faculty_subjects", uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "subject_id"}))
public class FacultySubject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    public Long getId() { return id; }
    public Faculty getFaculty() { return faculty; }
    public Subject getSubject() { return subject; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public void setSubject(Subject subject) { this.subject = subject; }
}
