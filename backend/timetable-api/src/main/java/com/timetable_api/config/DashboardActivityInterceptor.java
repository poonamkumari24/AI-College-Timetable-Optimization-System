package com.timetable_api.config;

import com.timetable_api.service.DashboardActivityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class DashboardActivityInterceptor implements HandlerInterceptor {
    private final DashboardActivityService activityService;

    public DashboardActivityInterceptor(DashboardActivityService activityService) {
        this.activityService = activityService;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception exception) {
        if (exception == null && response.getStatus() >= 200 && response.getStatus() < 300) {
            activityService.recordSuccessfulMutation(request.getMethod(), request.getRequestURI());
        }
    }
}
