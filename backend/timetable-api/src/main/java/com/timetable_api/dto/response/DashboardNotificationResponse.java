package com.timetable_api.dto.response;

import com.timetable_api.entity.DashboardNotificationType;
import java.time.LocalDateTime;

public record DashboardNotificationResponse(
        Long id,
        String title,
        String message,
        DashboardNotificationType type,
        String severity,
        boolean read,
        String relatedModule,
        Long relatedEntityId,
        LocalDateTime createdAt,
        LocalDateTime readAt) {}
