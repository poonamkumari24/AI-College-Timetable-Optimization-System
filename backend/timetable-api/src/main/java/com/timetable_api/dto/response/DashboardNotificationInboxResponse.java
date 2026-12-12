package com.timetable_api.dto.response;

import java.util.List;

public record DashboardNotificationInboxResponse(
        List<DashboardNotificationResponse> items,
        long unreadCount,
        long totalItems,
        int page,
        int totalPages) {}
