package com.timetable_api.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record DashboardSummaryResponse(
        AcademicSummary academic,
        FacultySummary faculty,
        FacilitySummary facilities,
        AvailabilitySummary availability,
        SchedulingSummary scheduling,
        TimetableSummary timetable,
        List<DepartmentCount> facultyByDepartment,
        List<FacilityCategoryUtilization> facilityUtilizationByCategory,
        List<DayCount> sessionsByDay) {

    public record AcademicSummary(
            long departments, long programs, long semesters, long sections, long subjects) {}

    public record FacultySummary(long total, long active, long inactive) {}

    public record FacilitySummary(
            long total,
            long active,
            long underMaintenance,
            long laboratories,
            long activeCapacity,
            double averageWeeklyUtilization) {}

    public record AvailabilitySummary(
            long eligibleFaculty,
            long submittedFaculty,
            long verifiedFaculty,
            long pendingVerification,
            long missingSubmissions,
            long protectedTimeSlots,
            long activeBlackouts,
            Double preferenceSatisfactionPercent) {}

    public record SchedulingSummary(
            long optimizationRuns,
            long editableDrafts,
            Long latestRunId,
            String latestRunStatus,
            String solverStatus,
            String algorithm,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            Double elapsedSeconds,
            Double objectiveValue,
            Long evaluations,
            Long branches,
            Long solverConflicts,
            Integer placedRequirements,
            Integer unplacedRequirements) {}

    public record TimetableSummary(
            long publishedTimetables,
            long scheduledSessions,
            long classesToday,
            long hardConflictCount,
            Long latestTimetableId,
            String latestTimetableName,
            String latestTimetableStatus,
            Integer latestVersion,
            Boolean latestValidationPassed) {}

    public record DepartmentCount(String department, long faculty) {}

    public record FacilityCategoryUtilization(
            String category, long facilities, double averageWeeklyUtilization) {}

    public record DayCount(String day, long sessions) {}
}
