package com.timetable_api.entity;

import jakarta.persistence.*;

@Entity
@Table(
        name = "faculty_teaching_assignments",
        uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "section_subject_id"}))
public class FacultyTeachingAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_subject_id", nullable = false)
    private SectionSubject sectionSubject;

    public Long getId() { return id; }
    public Faculty getFaculty() { return faculty; }
    public SectionSubject getSectionSubject() { return sectionSubject; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public void setSectionSubject(SectionSubject sectionSubject) { this.sectionSubject = sectionSubject; }
}
