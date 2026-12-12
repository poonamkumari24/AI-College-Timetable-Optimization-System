package com.timetable_api.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "timetables",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_timetable_scope_version",
        columnNames = {"academic_term_id", "academic_year", "scope_key", "version_number"}),
    indexes = {
        @Index(name = "idx_timetable_published", columnList = "status, published_at"),
        @Index(name = "idx_timetable_term_year", columnList = "academic_term_id, academic_year")
    }
)
public class Timetable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(nullable = false, length = 20)
    private String semester;

    @Column(length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_term_id")
    private Semester academicTerm;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "timetable_sections",
        joinColumns = @JoinColumn(name = "timetable_id"),
        inverseJoinColumns = @JoinColumn(name = "section_id")
    )
    private Set<Section> sections = new LinkedHashSet<>();

    @Column(name = "scope_key", length = 255)
    private String scopeKey;

    @Column(name = "version_number")
    private Integer versionNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TimetableStatus status = TimetableStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_timetable_id")
    private Timetable previousVersion;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Version
    @Column(name = "row_version")
    private Long rowVersion;

    @OneToMany(
        mappedBy = "timetable",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<TimetableEntry> entries = new ArrayList<>();

    public Timetable() {
    }

    public Long getId() {
        return id;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public String getSemester() {
        return semester;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Semester getAcademicTerm() {
        return academicTerm;
    }
    public Set<Section> getSections() { return sections; }
    public String getScopeKey() { return scopeKey; }
    public int getVersionNumber() { return versionNumber == null ? 1 : versionNumber; }
    public TimetableStatus getStatus() { return status; }
    public Timetable getPreviousVersion() { return previousVersion; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public Long getRowVersion() { return rowVersion; }
    public boolean isPublished() { return status == TimetableStatus.PUBLISHED || status == null; }

    public List<TimetableEntry> getEntries() {
        return entries;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setSemester(String semester) {
        this.semester = semester;
    }

    public void setAcademicTerm(Semester academicTerm) {
        this.academicTerm = academicTerm;
    }

    public void setSections(Set<Section> sections) { this.sections = sections; }
    public void setScopeKey(String scopeKey) { this.scopeKey = scopeKey; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public void setStatus(TimetableStatus status) { this.status = status; }
    public void setPreviousVersion(Timetable previousVersion) { this.previousVersion = previousVersion; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public void setEntries(List<TimetableEntry> entries) {
        this.entries = entries;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (versionNumber == null) versionNumber = 1;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}