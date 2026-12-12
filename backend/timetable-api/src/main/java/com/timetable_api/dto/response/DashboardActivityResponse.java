package com.timetable_api.dto.response;

import java.time.LocalDateTime;

public record DashboardActivityResponse(
        Long id,
        String actionType,
        String description,
        String module,
        String relatedEntityType,
        Long relatedEntityId,
        LocalDateTime createdAt) {}
