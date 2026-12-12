package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "schedule_optimization_runs")
public class ScheduleOptimizationRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "draft_id", nullable = false)
    private ScheduleDraft draft;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ScheduleRunStatus status = ScheduleRunStatus.QUEUED;

    @Column(name = "algorithm_name", nullable = false, length = 64)
    private String algorithmName = "OR-Tools CP-SAT";

    @Column(name = "solver_status", length = 24)
    private String solverStatus;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "evaluations")
    private Long evaluations;

    @Column(name = "branches")
    private Long branches;

    @Column(name = "solver_conflicts")
    private Long solverConflicts;

    @Column(name = "objective_value")
    private Double objectiveValue;

    @Column(name = "elapsed_seconds")
    private Double elapsedSeconds;

    @Column(name = "placed_requirements")
    private Integer placedRequirements;

    @Column(name = "unplaced_requirements")
    private Integer unplacedRequirements;

    @Column(name = "failure_details", length = 1000)
    private String failureDetails;

    @PrePersist
    void onCreate() {
        if (startedAt == null && status == ScheduleRunStatus.RUNNING) {
            startedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public ScheduleDraft getDraft() { return draft; }
    public ScheduleRunStatus getStatus() { return status; }
    public String getAlgorithmName() { return algorithmName; }
    public String getSolverStatus() { return solverStatus; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
    public Long getEvaluations() { return evaluations; }
    public Long getBranches() { return branches; }
    public Long getSolverConflicts() { return solverConflicts; }
    public Double getObjectiveValue() { return objectiveValue; }
    public Double getElapsedSeconds() { return elapsedSeconds; }
    public Integer getPlacedRequirements() { return placedRequirements; }
    public Integer getUnplacedRequirements() { return unplacedRequirements; }
    public String getFailureDetails() { return failureDetails; }
    public void setDraft(ScheduleDraft draft) { this.draft = draft; }
    public void setStatus(ScheduleRunStatus status) { this.status = status; }
    public void setSolverStatus(String solverStatus) { this.solverStatus = solverStatus; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
    public void setEvaluations(Long evaluations) { this.evaluations = evaluations; }
    public void setBranches(Long branches) { this.branches = branches; }
    public void setSolverConflicts(Long solverConflicts) { this.solverConflicts = solverConflicts; }
    public void setObjectiveValue(Double objectiveValue) { this.objectiveValue = objectiveValue; }
    public void setElapsedSeconds(Double elapsedSeconds) { this.elapsedSeconds = elapsedSeconds; }
    public void setPlacedRequirements(Integer placedRequirements) { this.placedRequirements = placedRequirements; }
    public void setUnplacedRequirements(Integer unplacedRequirements) { this.unplacedRequirements = unplacedRequirements; }
    public void setFailureDetails(String failureDetails) { this.failureDetails = failureDetails; }
}
