package com.timetable_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "dashboard_notifications",
        indexes = {
            @Index(name = "idx_dashboard_notification_read_created", columnList = "is_read, created_at")
        })
public class DashboardNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DashboardNotificationType type;

    @Column(nullable = false, length = 16)
    private String severity;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "related_module", length = 40)
    private String relatedModule;

    @Column(name = "related_entity_id")
    private Long relatedEntityId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public DashboardNotificationType getType() { return type; }
    public String getSeverity() { return severity; }
    public boolean isRead() { return read; }
    public String getRelatedModule() { return relatedModule; }
    public Long getRelatedEntityId() { return relatedEntityId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReadAt() { return readAt; }
    public void setTitle(String title) { this.title = title; }
    public void setMessage(String message) { this.message = message; }
    public void setType(DashboardNotificationType type) { this.type = type; }
    public void setSeverity(String severity) { this.severity = severity; }
    public void setRelatedModule(String relatedModule) { this.relatedModule = relatedModule; }
    public void setRelatedEntityId(Long relatedEntityId) { this.relatedEntityId = relatedEntityId; }
    public void markRead() {
        if (!read) {
            read = true;
            readAt = LocalDateTime.now();
        }
    }
}
