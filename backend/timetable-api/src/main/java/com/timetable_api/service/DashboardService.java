package com.timetable_api.service;

import com.timetable_api.dto.response.AvailabilitySummaryResponse;
import com.timetable_api.dto.response.DashboardSummaryResponse;
import com.timetable_api.dto.response.RoomResponse;
import com.timetable_api.dto.response.TimetableResponse;
import com.timetable_api.entity.FacultyStatus;
import com.timetable_api.entity.RoomCategory;
import com.timetable_api.entity.RoomStatus;
import com.timetable_api.entity.ScheduleDraft;
import com.timetable_api.entity.ScheduleDraftStatus;
import com.timetable_api.entity.ScheduleOptimizationRun;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.DepartmentRepository;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.ProgramRepository;
import com.timetable_api.repository.ScheduleDraftRepository;
import com.timetable_api.repository.ScheduleOptimizationRunRepository;
import com.timetable_api.repository.SectionRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.SubjectRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private static final EnumSet<ScheduleDraftStatus> EDITABLE_DRAFT_STATUSES = EnumSet.of(
            ScheduleDraftStatus.DRAFT,
            ScheduleDraftStatus.OPTIMIZING,
            ScheduleDraftStatus.READY_FOR_VALIDATION,
            ScheduleDraftStatus.VALIDATED,
            ScheduleDraftStatus.FAILED);

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final RoomService roomService;
    private final AvailabilityWorkflowService availabilityService;
    private final ScheduleDraftRepository draftRepository;
    private final ScheduleOptimizationRunRepository runRepository;
    private final TimetableService timetableService;
    private final TimetableEntryRepository entryRepository;

    public DashboardService(
            DepartmentRepository departmentRepository,
            ProgramRepository programRepository,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            FacultyRepository facultyRepository,
            RoomService roomService,
            AvailabilityWorkflowService availabilityService,
            ScheduleDraftRepository draftRepository,
            ScheduleOptimizationRunRepository runRepository,
            TimetableService timetableService,
            TimetableEntryRepository entryRepository) {
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.roomService = roomService;
        this.availabilityService = availabilityService;
        this.draftRepository = draftRepository;
        this.runRepository = runRepository;
        this.timetableService = timetableService;
        this.entryRepository = entryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(Long semesterId) {
        if (semesterId != null && !semesterRepository.existsById(semesterId)) {
            throw new ResourceNotFoundException("Semester not found with id: " + semesterId);
        }

        List<TimetableResponse> published = timetableService.getPublishedTimetables(
                semesterId, null, null, null, null);
        long sessionCount = 0;
        long hardConflictCount = 0;
        Boolean latestValidationPassed = null;
        for (int index = 0; index < published.size(); index++) {
            TimetableResponse timetable = published.get(index);
            sessionCount += timetable.getEntryCount();
            var validation = timetableService.validate(timetable.getId());
            hardConflictCount += validation.hardConflictCount();
            if (index == 0) latestValidationPassed = validation.valid();
        }

        AvailabilitySummaryResponse availability = availabilityService.getSummary(semesterId);
        long verified = Math.max(0, availability.submittedFaculty() - availability.pendingVerification());
        long missing = Math.max(0, availability.eligibleFaculty() - availability.submittedFaculty());

        ScheduleOptimizationRun latestRun = latestRun(semesterId);
        List<ScheduleDraft> drafts = semesterId == null
                ? draftRepository.findAll()
                : draftRepository.findBySemesterIdOrderByUpdatedAtDesc(semesterId);
        long editableDrafts = drafts.stream()
                .filter(draft -> EDITABLE_DRAFT_STATUSES.contains(draft.getStatus()))
                .count();

        List<Object[]> dailyCounts = entryRepository.countPublishedEntriesByDay(
                TimetableStatus.PUBLISHED, semesterId);
        List<DashboardSummaryResponse.DayCount> sessionsByDay = dailyCounts.stream()
                .map(row -> new DashboardSummaryResponse.DayCount(
                        String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .sorted(Comparator.comparingInt(point -> dayOrder(point.day())))
                .toList();
        long classesToday = sessionsByDay.stream()
                .filter(point -> point.day().equalsIgnoreCase(LocalDate.now().getDayOfWeek().name()))
                .mapToLong(DashboardSummaryResponse.DayCount::sessions)
                .sum();

        List<RoomResponse> rooms = roomService.getAllRooms(null, null, null, null, null, null);
        long activeFacilities = rooms.stream()
                .filter(room -> RoomStatus.ACTIVE.name().equals(room.getStatus()))
                .count();
        long maintenanceFacilities = rooms.stream()
                .filter(room -> RoomStatus.MAINTENANCE.name().equals(room.getStatus()))
                .count();
        long laboratories = rooms.stream()
                .filter(room -> room.getCategory() != null
                        && RoomCategory.valueOf(room.getCategory()).isLab())
                .count();
        long activeCapacity = rooms.stream()
                .filter(room -> RoomStatus.ACTIVE.name().equals(room.getStatus()))
                .map(RoomResponse::getCapacity)
                .filter(capacity -> capacity != null)
                .mapToLong(Integer::longValue)
                .sum();
        double averageUtilization = rooms.stream()
                .mapToDouble(RoomResponse::getWeeklyUtilization)
                .average()
                .orElse(0);

        List<DashboardSummaryResponse.FacilityCategoryUtilization> facilityCategories =
                facilityCategories(rooms);
        List<DashboardSummaryResponse.DepartmentCount> facultyByDepartment =
                facultyRepository.countByDepartment(null).stream()
                        .map(row -> new DashboardSummaryResponse.DepartmentCount(
                                String.valueOf(row[0]), ((Number) row[1]).longValue()))
                        .toList();

        return new DashboardSummaryResponse(
                new DashboardSummaryResponse.AcademicSummary(
                        departmentRepository.count(),
                        programRepository.count(),
                        semesterRepository.count(),
                        sectionRepository.count(),
                        subjectRepository.count()),
                new DashboardSummaryResponse.FacultySummary(
                        facultyRepository.countInDepartment(null),
                        facultyRepository.countActiveInDepartment(null, FacultyStatus.ACTIVE),
                        facultyRepository.countInDepartment(null)
                                - facultyRepository.countActiveInDepartment(null, FacultyStatus.ACTIVE)),
                new DashboardSummaryResponse.FacilitySummary(
                        rooms.size(),
                        activeFacilities,
                        maintenanceFacilities,
                        laboratories,
                        activeCapacity,
                        roundOneDecimal(averageUtilization)),
                new DashboardSummaryResponse.AvailabilitySummary(
                        availability.eligibleFaculty(),
                        availability.submittedFaculty(),
                        verified,
                        availability.pendingVerification(),
                        missing,
                        availability.protectedTimeSlots(),
                        availability.activeBlackouts(),
                        availability.preferenceSatisfactionPercent()),
                toSchedulingSummary(latestRun, semesterId, editableDrafts),
                toTimetableSummary(
                        published, sessionCount, classesToday, hardConflictCount, latestValidationPassed),
                facultyByDepartment,
                facilityCategories,
                sessionsByDay);
    }

    private ScheduleOptimizationRun latestRun(Long semesterId) {
        List<ScheduleOptimizationRun> runs = semesterId == null
                ? runRepository.findTopByOrderByIdDesc()
                : runRepository.findTopByDraft_Semester_IdOrderByIdDesc(semesterId);
        return runs.isEmpty() ? null : runs.get(0);
    }

    private DashboardSummaryResponse.SchedulingSummary toSchedulingSummary(
            ScheduleOptimizationRun run, Long semesterId, long editableDrafts) {
        long runCount = semesterId == null
                ? runRepository.count()
                : runRepository.countByDraft_Semester_Id(semesterId);
        if (run == null) {
            return new DashboardSummaryResponse.SchedulingSummary(
                    runCount, editableDrafts, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        return new DashboardSummaryResponse.SchedulingSummary(
                runCount,
                editableDrafts,
                run.getId(),
                run.getStatus() == null ? null : run.getStatus().name(),
                run.getSolverStatus(),
                run.getAlgorithmName(),
                run.getStartedAt(),
                run.getEndedAt(),
                run.getElapsedSeconds(),
                run.getObjectiveValue(),
                run.getEvaluations(),
                run.getBranches(),
                run.getSolverConflicts(),
                run.getPlacedRequirements(),
                run.getUnplacedRequirements());
    }

    private static DashboardSummaryResponse.TimetableSummary toTimetableSummary(
            List<TimetableResponse> published,
            long sessions,
            long classesToday,
            long conflicts,
            Boolean latestValidationPassed) {
        if (published.isEmpty()) {
            return new DashboardSummaryResponse.TimetableSummary(
                    0, sessions, classesToday, conflicts, null, null, null, null, null);
        }
        TimetableResponse latest = published.get(0);
        return new DashboardSummaryResponse.TimetableSummary(
                published.size(),
                sessions,
                classesToday,
                conflicts,
                latest.getId(),
                latest.getName(),
                latest.getStatus(),
                latest.getVersionNumber(),
                latestValidationPassed);
    }

    private static List<DashboardSummaryResponse.FacilityCategoryUtilization> facilityCategories(
            List<RoomResponse> rooms) {
        Map<String, List<RoomResponse>> byCategory = new LinkedHashMap<>();
        for (RoomResponse room : rooms) {
            String category = room.getCategory() == null ? "OTHER" : room.getCategory();
            byCategory.computeIfAbsent(category, ignored -> new ArrayList<>()).add(room);
        }
        return byCategory.entrySet().stream()
                .map(entry -> new DashboardSummaryResponse.FacilityCategoryUtilization(
                        entry.getKey(),
                        entry.getValue().size(),
                        roundOneDecimal(entry.getValue().stream()
                                .mapToDouble(RoomResponse::getWeeklyUtilization)
                                .average()
                                .orElse(0))))
                .toList();
    }

    private static int dayOrder(String day) {
        try {
            return DayOfWeek.valueOf(day.toUpperCase()).getValue();
        } catch (IllegalArgumentException exception) {
            return Integer.MAX_VALUE;
        }
    }

    private static double roundOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
