package com.timetable_api.controller;

import com.timetable_api.dto.response.DashboardActivityResponse;
import com.timetable_api.dto.response.DashboardNotificationInboxResponse;
import com.timetable_api.dto.response.DashboardNotificationResponse;
import com.timetable_api.service.DashboardActivityService;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "http://localhost:5173")
public class DashboardActivityController {
    private final DashboardActivityService activityService;

    public DashboardActivityController(DashboardActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping("/activities")
    public Page<DashboardActivityResponse> getActivities(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(size = 8, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC)
                    Pageable pageable) {
        return activityService.getActivities(module, from, to, pageable);
    }

    @GetMapping("/notifications")
    public DashboardNotificationInboxResponse getNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 8, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC)
                    Pageable pageable) {
        return activityService.getNotifications(unreadOnly, pageable);
    }

    @PatchMapping("/notifications/{id}/read")
    public DashboardNotificationResponse markNotificationRead(@PathVariable Long id) {
        return activityService.markNotificationRead(id);
    }

    @PatchMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllNotificationsRead() {
        activityService.markAllNotificationsRead();
    }
}
