package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "schedule_operations")
public class ScheduleOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "draft_id", nullable = false)
    private ScheduleDraft draft;

    @Column(name = "operation_type", nullable = false, length = 24)
    private String operationType;

    @Lob
    @Column(name = "previous_state")
    private String previousState;

    @Lob
    @Column(name = "new_state")
    private String newState;

    @Column(nullable = false)
    private Boolean undone = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "undone_at")
    private LocalDateTime undoneAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public ScheduleDraft getDraft() { return draft; }
    public String getOperationType() { return operationType; }
    public String getPreviousState() { return previousState; }
    public String getNewState() { return newState; }
    public boolean isUndone() { return Boolean.TRUE.equals(undone); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUndoneAt() { return undoneAt; }
    public void setDraft(ScheduleDraft draft) { this.draft = draft; }
    public void setOperationType(String operationType) { this.operationType = operationType; }
    public void setPreviousState(String previousState) { this.previousState = previousState; }
    public void setNewState(String newState) { this.newState = newState; }
    public void setUndone(Boolean undone) { this.undone = undone; }
    public void setUndoneAt(LocalDateTime undoneAt) { this.undoneAt = undoneAt; }
}
