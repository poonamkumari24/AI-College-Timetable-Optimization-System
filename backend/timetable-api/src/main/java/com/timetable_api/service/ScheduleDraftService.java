package com.timetable_api.service;

import com.timetable_api.dto.request.DraftAssignmentRequest;
import com.timetable_api.dto.request.GenerateTimetableRequest;
import com.timetable_api.dto.request.ScheduleReadinessRequest;
import com.timetable_api.dto.request.ScheduleDraftRequest;
import com.timetable_api.dto.response.*;
import com.timetable_api.entity.*;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.*;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleDraftService {
    private record RequirementKey(Long sectionId, Long subjectId) {}
    private record RevisionSeed(TimetableEntry entry, int durationPeriods) {}
    private record AssignmentSnapshot(
            Long requirementId,
            Integer unitIndex,
            Long facultyId,
            Long roomId,
            Long timeSlotId,
            Integer durationPeriods,
            Boolean locked,
            String placementSource) {}

    private final ScheduleDraftRepository draftRepository;
    private final DraftAssignmentRepository assignmentRepository;
    private final ScheduleOptimizationRunRepository runRepository;
    private final ScheduleOperationRepository operationRepository;
    private final ScheduleSolverLogRepository logRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SectionSubjectRepository requirementRepository;
    private final FacultyRepository facultyRepository;
    private final RoomRepository roomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyTeachingAssignmentRepository facultyTeachingAssignmentRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TimetableVersioningService timetableVersioningService;
    private final TimetableSolverService solverService;
    private final FacultyAvailabilityService facultyAvailabilityService;
    private final FacilityBlackoutService facilityBlackoutService;
    private final SchedulingConstraintService constraintService;
    public ScheduleDraftService(
            ScheduleDraftRepository draftRepository,
            DraftAssignmentRepository assignmentRepository,
            ScheduleOptimizationRunRepository runRepository,
            ScheduleOperationRepository operationRepository,
            ScheduleSolverLogRepository logRepository,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            SectionSubjectRepository requirementRepository,
            FacultyRepository facultyRepository,
            RoomRepository roomRepository,
            TimeSlotRepository timeSlotRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyTeachingAssignmentRepository facultyTeachingAssignmentRepository,
            TimetableRepository timetableRepository,
            TimetableEntryRepository timetableEntryRepository,
            TimetableVersioningService timetableVersioningService,
            TimetableSolverService solverService,
            FacultyAvailabilityService facultyAvailabilityService,
            FacilityBlackoutService facilityBlackoutService,
            SchedulingConstraintService constraintService) {
        this.draftRepository = draftRepository;
        this.assignmentRepository = assignmentRepository;
        this.runRepository = runRepository;
        this.operationRepository = operationRepository;
        this.logRepository = logRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.requirementRepository = requirementRepository;
        this.facultyRepository = facultyRepository;
        this.roomRepository = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.facultyTeachingAssignmentRepository = facultyTeachingAssignmentRepository;
        this.timetableRepository = timetableRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.timetableVersioningService = timetableVersioningService;
        this.solverService = solverService;
        this.facultyAvailabilityService = facultyAvailabilityService;
        this.facilityBlackoutService = facilityBlackoutService;
        this.constraintService = constraintService;
    }

    @Transactional(readOnly = true)
    public List<ScheduleDraftResponse> listDrafts(Long semesterId) {
        List<ScheduleDraft> drafts = semesterId == null
                ? draftRepository.findAll()
                : draftRepository.findBySemesterIdOrderByUpdatedAtDesc(semesterId);
        return drafts.stream().map(this::toDraftResponse).toList();
    }

    @Transactional(readOnly = true)
    public ScheduleReadinessResponse checkReadiness(ScheduleReadinessRequest request) {
        Semester semester = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Semester not found with id: " + request.semesterId()));
        if (new HashSet<>(request.sectionIds()).size() != request.sectionIds().size()) {
            throw new IllegalArgumentException("Select each section only once.");
        }
        List<Section> sections = sectionRepository.findAllById(request.sectionIds());
        if (sections.size() != request.sectionIds().size()
                || sections.stream().anyMatch(section ->
                        !section.getSemester().getId().equals(semester.getId()))) {
            throw new IllegalArgumentException("Every selected section must belong to the selected semester.");
        }

        SchedulingConstraintConfig constraints = constraintService.getExisting();
        SchedulingConstraintConfig effectiveConstraints = constraints == null
                ? new SchedulingConstraintConfig()
                : constraints;
        List<ScheduleReadinessIssue> issues = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (constraints == null || !constraints.isConfigured()
                || effectiveConstraints.getWorkingDays().isEmpty()) {
            issues.add(readinessIssue(
                    "CONSTRAINTS_NOT_CONFIGURED",
                    "Configure institutional working days and hours before generating a timetable.",
                    null,
                    null));
        }

        List<TimeSlot> validSlots = timeSlotRepository.findAll().stream()
                .filter(slot -> TimetableSolverService.isConfiguredWorkingSlot(slot, effectiveConstraints))
                .sorted(java.util.Comparator.comparing(TimeSlot::getDayOfWeek)
                        .thenComparing(TimeSlot::getPeriodNumber))
                .toList();
        if (validSlots.isEmpty()) {
            issues.add(readinessIssue(
                    "NO_VALID_TIME_SLOTS",
                    "No configured time periods fit the selected institutional working days and hours.",
                    null,
                    null));
        }

        List<SectionSubject> requirements = requirementRepository.findBySectionIdIn(request.sectionIds());
        int requiredSessions = requirements.stream()
                .filter(item -> item.getWeeklyPeriods() != null && item.getWeeklyPeriods() > 0)
                .mapToInt(this::unitCount)
                .sum();
        int requiredPeriods = requirements.stream()
                .filter(item -> item.getWeeklyPeriods() != null && item.getWeeklyPeriods() > 0)
                .mapToInt(SectionSubject::getWeeklyPeriods)
                .sum();
        if (requirements.isEmpty()) {
            issues.add(readinessIssue(
                    "NO_CURRICULUM_REQUIREMENTS",
                    "No subjects with weekly period requirements are assigned to the selected sections.",
                    null,
                    null));
        }

        Map<Long, List<FacultyAvailability>> availabilityByFaculty = new java.util.HashMap<>();
        List<FacultyAvailability> allAvailability = facultyAvailabilityService.getAll().stream()
                .filter(item -> item.getSemester() == null
                        || item.getSemester().getId().equals(semester.getId()))
                .toList();
        allAvailability.forEach(item -> availabilityByFaculty
                .computeIfAbsent(item.getFaculty().getId(), ignored -> new ArrayList<>())
                .add(item));
        if (allAvailability.isEmpty()) {
            warnings.add(
                    "No faculty availability records are configured for this semester; eligible faculty are treated as available within institutional hours.");
        }

        Set<Long> selectedSectionIds = sections.stream().map(Section::getId)
                .collect(java.util.stream.Collectors.toSet());
        List<TimetableEntry> fixedCommitments = timetableEntryRepository
                .findActivePublishedEntriesByAcademicYear(
                        request.academicYear().trim(), TimetableStatus.PUBLISHED)
                .stream()
                .filter(entry -> !selectedSectionIds.contains(entry.getSection().getId()))
                .toList();
        List<Room> activeRooms = roomRepository.findAll().stream()
                .filter(room -> room.getStatus() == null || room.getStatus() == RoomStatus.ACTIVE)
                .toList();
        List<FacilityBlackout> activeBlackouts = facilityBlackoutService.getApplicable(semester.getId());

        Map<Long, Integer> requiredPeriodsBySection = new java.util.HashMap<>();
        requirements.forEach(item -> requiredPeriodsBySection.merge(
                item.getSection().getId(),
                item.getWeeklyPeriods() == null ? 0 : item.getWeeklyPeriods(),
                Integer::sum));
        for (Section section : sections) {
            int sectionPeriods = requiredPeriodsBySection.getOrDefault(section.getId(), 0);
            if (section.getStudentCount() == null || section.getStudentCount() < 1) {
                issues.add(readinessIssue(
                        "STUDENT_STRENGTH_MISSING",
                        "Enter a positive student count for Section " + section.getName()
                                + " so room capacity can be checked.",
                        section,
                        null));
            }
            if (sectionPeriods > validSlots.size()) {
                issues.add(readinessIssue(
                        "WEEKLY_CAPACITY_EXCEEDED",
                        "Section " + section.getName() + " requires " + sectionPeriods
                                + " weekly periods, but only " + validSlots.size()
                                + " valid periods are configured.",
                        section,
                        null));
            }
        }

        for (SectionSubject requirement : requirements) {
            Section section = requirement.getSection();
            Subject subject = requirement.getSubject();
            Integer weeklyPeriods = requirement.getWeeklyPeriods();
            int duration = duration(requirement);
            if (weeklyPeriods == null || weeklyPeriods < 1) {
                issues.add(readinessIssue(
                        "WEEKLY_PERIODS_MISSING",
                        subject.getCode() + " has no positive weekly period requirement.",
                        section,
                        subject));
                continue;
            }
            if (duration > 1 && weeklyPeriods % duration != 0) {
                issues.add(readinessIssue(
                        "INVALID_SESSION_DURATION",
                        subject.getCode() + " requires " + weeklyPeriods
                                + " weekly periods, which cannot be split into " + duration
                                + "-period sessions.",
                        section,
                        subject));
                continue;
            }
            if (duration > 1 && validSlots.stream().noneMatch(slot ->
                    TimetableSolverService.hasContiguousPeriods(validSlots, slot, duration))) {
                issues.add(readinessIssue(
                        "CONTIGUOUS_SESSION_UNAVAILABLE",
                        subject.getCode() + " requires a contiguous " + duration
                                + "-period session, but no configured period block is long enough.",
                        section,
                        subject));
            }

            List<Faculty> eligible = eligibleFaculty(requirement).stream()
                    .filter(item -> item.getStatus() == FacultyStatus.ACTIVE)
                    .toList();
            if (eligible.isEmpty()) {
                issues.add(readinessIssue(
                        "ELIGIBLE_FACULTY_MISSING",
                        subject.getCode() + " cannot be scheduled because no active eligible faculty member is assigned.",
                        section,
                        subject));
                continue;
            }
            List<Faculty> facultyWithAvailabilityData = eligible.stream()
                    .filter(item -> !availabilityByFaculty.getOrDefault(item.getId(), List.of()).isEmpty())
                    .toList();
            if (facultyWithAvailabilityData.isEmpty()) {
                warnings.add(subject.getCode()
                        + " has no explicit faculty availability data; eligible faculty are treated as available by default.");
            }

            boolean facultyHasValidSlot = eligible.stream().anyMatch(candidate -> validSlots.stream().anyMatch(slot ->
                    TimetableSolverService.hasContiguousPeriods(validSlots, slot, duration)
                            && TimetableSolverService.isInstitutionalWindowAllowed(
                                    slot, duration, validSlots, effectiveConstraints)
                            && TimetableSolverService.isFacultyAvailable(
                                    slot, duration, validSlots,
                                    availabilityByFaculty.getOrDefault(candidate.getId(), List.of()))
                            && !TimetableSolverService.hasExternalResourceConflict(
                                    fixedCommitments, candidate.getId(), null, slot, duration)));
            if (!validSlots.isEmpty() && !facultyHasValidSlot) {
                issues.add(readinessIssue(
                        "NO_FACULTY_TIME_AVAILABLE",
                        subject.getCode()
                                + " has eligible faculty, but none can teach during a valid uncommitted period.",
                        section,
                        subject));
            }

            List<Room> suitableRooms = activeRooms.stream()
                    .filter(room -> TimetableSolverService.isRoomSuitableForSubject(
                            room, subject, section.getStudentCount(), duration))
                    .toList();
            if (suitableRooms.isEmpty()) {
                issues.add(readinessIssue(
                        "SUITABLE_ROOM_MISSING",
                        subject.getCode()
                                + " has no active room with sufficient capacity, suitable type, and required equipment.",
                        section,
                        subject));
                continue;
            }
            boolean roomHasValidSlot = suitableRooms.stream().anyMatch(room -> validSlots.stream().anyMatch(slot ->
                    TimetableSolverService.hasContiguousPeriods(validSlots, slot, duration)
                            && isRoomAvailableForReadiness(
                                    room, slot, duration, validSlots, activeBlackouts, fixedCommitments)));
            if (!validSlots.isEmpty() && !roomHasValidSlot) {
                issues.add(readinessIssue(
                        "NO_ROOM_TIME_AVAILABLE",
                        subject.getCode() + " has suitable rooms, but none are available in a valid period.",
                        section,
                        subject));
            }
        }

        return new ScheduleReadinessResponse(
                issues.isEmpty(),
                semester.getId(),
                List.copyOf(request.sectionIds()),
                requiredSessions,
                requiredPeriods,
                validSlots.size(),
                List.copyOf(issues),
                warnings.stream().distinct().toList());
    }

    @Transactional
    public ScheduleDraftResponse createDraft(ScheduleDraftRequest request) {
        Semester semester = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Semester not found with id: " + request.semesterId()));
        List<Section> sections = sectionRepository.findAllById(request.sectionIds());
        if (sections.size() != new HashSet<>(request.sectionIds()).size()) {
            throw new ResourceNotFoundException("One or more selected sections were not found.");
        }
        if (sections.isEmpty() || sections.stream().anyMatch(section ->
                !section.getSemester().getId().equals(semester.getId()))) {
            throw new IllegalArgumentException("Every selected section must belong to the selected semester.");
        }
        ScheduleDraft draft = new ScheduleDraft();
        draft.setSemester(semester);
        draft.setSections(new LinkedHashSet<>(sections));
        draft.setAcademicYear(request.academicYear().trim());
        draft.setName(request.name().trim());
        draft.setDescription(request.description());
        return toDraftResponse(draftRepository.save(draft));
    }

    @Transactional
    public ScheduleDraftResponse createRevision(Long timetableId) {
        Timetable published = timetableRepository.findById(timetableId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Timetable not found with id: " + timetableId));
        if (!published.isPublished() && published.getStatus() != TimetableStatus.SUPERSEDED) {
            throw new IllegalArgumentException("Only a published timetable can be used as a revision source.");
        }

        List<TimetableEntry> entries = timetableEntryRepository
                .findByTimetableIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(timetableId);
        Set<Section> sections = new LinkedHashSet<>(published.getSections());
        entries.stream().map(TimetableEntry::getSection).forEach(sections::add);
        if (sections.isEmpty()) {
            throw new IllegalArgumentException("The selected timetable has no sections to revise.");
        }

        Semester semester = published.getAcademicTerm();
        if (semester == null) {
            Set<Long> semesterIds = sections.stream()
                    .map(section -> section.getSemester().getId())
                    .collect(java.util.stream.Collectors.toSet());
            if (semesterIds.size() != 1) {
                throw new IllegalArgumentException(
                        "The legacy timetable has no single academic semester and cannot be revised safely.");
            }
            semester = sections.iterator().next().getSemester();
        }
        Semester selectedSemester = semester;
        if (sections.stream().anyMatch(section ->
                !section.getSemester().getId().equals(selectedSemester.getId()))) {
            throw new IllegalArgumentException("The timetable contains sections from different semesters.");
        }

        List<SectionSubject> requirements = requirementRepository.findBySectionIdIn(
                sections.stream().map(Section::getId).toList());
        java.util.Map<RequirementKey, SectionSubject> requirementByScope = new java.util.HashMap<>();
        requirements.forEach(requirement -> requirementByScope.put(
                new RequirementKey(
                        requirement.getSection().getId(), requirement.getSubject().getId()),
                requirement));

        ScheduleDraft draft = new ScheduleDraft();
        draft.setSemester(selectedSemester);
        draft.setSections(sections);
        draft.setAcademicYear(published.getAcademicYear());
        String sourceName = published.getName() == null || published.getName().isBlank()
                ? published.getSemester()
                : published.getName();
        draft.setName("Revision of " + sourceName + " v" + published.getVersionNumber());
        draft.setDescription("Revision of published timetable #" + published.getId());
        draft.setStatus(ScheduleDraftStatus.READY_FOR_VALIDATION);
        draft = draftRepository.save(draft);

        java.util.Map<Long, Integer> nextUnitByRequirement = new java.util.HashMap<>();
        List<DraftAssignment> assignments = new ArrayList<>();
        for (RevisionSeed seed : groupLegacySessions(entries)) {
            TimetableEntry source = seed.entry();
            SectionSubject requirement = requirementByScope.get(new RequirementKey(
                    source.getSection().getId(), source.getSubject().getId()));
            if (requirement == null) {
                throw new IllegalArgumentException(
                        "A published session no longer has a matching section-subject requirement.");
            }
            int unitIndex = nextUnitByRequirement.getOrDefault(requirement.getId(), 0);
            validateUnitIndex(requirement, unitIndex);
            DraftAssignment assignment = new DraftAssignment();
            assignment.setDraft(draft);
            assignment.setRequirement(requirement);
            assignment.setUnitIndex(unitIndex);
            assignment.setFaculty(source.getFaculty());
            assignment.setRoom(source.getRoom());
            assignment.setTimeSlot(source.getTimeSlot());
            assignment.setDurationPeriods(seed.durationPeriods());
            assignment.setLocked(source.isLocked());
            assignment.setPlacementSource("MANUAL");
            assignments.add(assignment);
            nextUnitByRequirement.put(requirement.getId(), unitIndex + 1);
        }
        List<DraftAssignment> savedAssignments = assignmentRepository.saveAll(assignments);
        ScheduleValidationResponse validation = validateState(draft, savedAssignments);
        draft.setStatus(validation.valid()
                ? ScheduleDraftStatus.VALIDATED
                : ScheduleDraftStatus.READY_FOR_VALIDATION);
        draft.touch();
        return toDraftResponse(draftRepository.save(draft));
    }

    @Transactional(readOnly = true)
    public ScheduleDraftResponse getDraft(Long draftId) {
        return toDraftResponse(requireDraft(draftId));
    }

    @Transactional(readOnly = true)
    public List<DraftAssignmentResponse> getAssignments(Long draftId) {
        requireDraft(draftId);
        return assignmentRepository.findByDraftIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(draftId)
                .stream().map(this::toAssignmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<UnassignedRequirementResponse> getUnassigned(Long draftId) {
        ScheduleDraft draft = requireDraft(draftId);
        return getUnassigned(draft, assignmentRepository.findByDraftId(draftId));
    }

    @Transactional(readOnly = true)
    public ScheduleSummaryResponse getSummary(Long draftId) {
        ScheduleDraft draft = requireDraft(draftId);
        ScheduleValidationResponse validation = validateState(
                draft, assignmentRepository.findByDraftId(draftId));
        return new ScheduleSummaryResponse(
                draftId,
                draft.getStatus().name(),
                validation.totalRequirements(),
                validation.assignedRequirements(),
                validation.unassignedRequirements(),
                validation.hardConflictCount(),
                (int) facultyRepository.findAll().stream()
                        .filter(item -> item.getStatus() == FacultyStatus.ACTIVE).count(),
                (int) roomRepository.findAll().stream()
                        .filter(item -> item.getStatus() == null || item.getStatus() == RoomStatus.ACTIVE).count(),
                timeSlotRepository.findAll().size());
    }

    @Transactional
    public DraftAssignmentResponse createAssignment(Long draftId, DraftAssignmentRequest request) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> before = assignmentRepository.findByDraftId(draftId);
        SectionSubject requirement = requireRequirement(draft, request.requirementId());
        if (assignmentRepository.existsByDraftIdAndRequirementIdAndUnitIndex(
                draftId, request.requirementId(), request.unitIndex())) {
            throw new IllegalArgumentException("This requirement unit is already assigned in the draft.");
        }
        validateUnitIndex(requirement, request.unitIndex());
        DraftAssignment assignment = newAssignment(draft, requirement, request);
        validatePlacement(assignment, before, null);
        DraftAssignment saved = assignmentRepository.save(assignment);
        recordOperation(draft, "PLACE", before);
        return toAssignmentResponse(saved);
    }

    @Transactional
    public DraftAssignmentResponse updateAssignment(
            Long draftId, Long assignmentId, DraftAssignmentRequest request) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> before = assignmentRepository.findByDraftId(draftId);
        DraftAssignment assignment = assignmentRepository.findByIdAndDraftId(assignmentId, draftId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Draft assignment not found with id: " + assignmentId));
        SectionSubject requirement = requireRequirement(draft, request.requirementId());
        validateUnitIndex(requirement, request.unitIndex());
        if (!assignment.getRequirement().getId().equals(request.requirementId())
                || !assignment.getUnitIndex().equals(request.unitIndex())) {
            if (assignmentRepository.existsByDraftIdAndRequirementIdAndUnitIndex(
                    draftId, request.requirementId(), request.unitIndex())) {
                throw new IllegalArgumentException("This requirement unit is already assigned in the draft.");
            }
        }
        assignment.setRequirement(requirement);
        assignment.setUnitIndex(request.unitIndex());
        assignment.setFaculty(requireFaculty(request.facultyId()));
        assignment.setRoom(requireRoom(request.roomId()));
        assignment.setTimeSlot(requireTimeSlot(request.timeSlotId()));
        assignment.setDurationPeriods(duration(requirement));
        assignment.setLocked(Boolean.TRUE.equals(request.locked()));
        assignment.setPlacementSource("MANUAL");
        validatePlacement(assignment, before, assignmentId);
        DraftAssignment saved = assignmentRepository.save(assignment);
        recordOperation(draft, "MOVE", before);
        return toAssignmentResponse(saved);
    }

    @Transactional
    public void deleteAssignment(Long draftId, Long assignmentId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> before = assignmentRepository.findByDraftId(draftId);
        DraftAssignment assignment = assignmentRepository.findByIdAndDraftId(assignmentId, draftId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Draft assignment not found with id: " + assignmentId));
        if (assignment.isLocked()) {
            throw new IllegalArgumentException("Unlock this placement before removing it.");
        }
        assignmentRepository.delete(assignment);
        recordOperation(draft, "REMOVE", before);
    }

    @Transactional
    public ScheduleOptimizationRunResponse optimize(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> before = assignmentRepository.findByDraftId(draftId);
        if (before.stream().anyMatch(DraftAssignment::isLocked)) {
            throw new IllegalArgumentException(
                    "Optimization does not yet support pinned placements. Unlock them or remove them before running the solver.");
        }
        ScheduleOptimizationRun run = new ScheduleOptimizationRun();
        run.setDraft(draft);
        run.setStatus(ScheduleRunStatus.RUNNING);
        run.setStartedAt(LocalDateTime.now());
        run = runRepository.save(run);
        addLog(run, "STARTED", "OR-Tools CP-SAT optimization started.");

        assignmentRepository.deleteAll(before);
        assignmentRepository.flush();
        draft.setStatus(ScheduleDraftStatus.OPTIMIZING);
        draft.touch();
        draftRepository.save(draft);

        GenerateTimetableRequest request = new GenerateTimetableRequest();
        request.setSemesterId(draft.getSemester().getId());
        request.setAcademicYear(draft.getAcademicYear());
        request.setSectionIds(draft.getSections().stream().map(Section::getId).toList());
        TimetableSolverService.DraftSolveResult result = solverService.generateDraft(request, draft);

        applySolverResult(draft, run, result, before);
        run = runRepository.save(run);
        draftRepository.save(draft);
        return toRunResponse(run);
    }

    @Transactional
    public ScheduleOptimizationRunResponse startFreshOptimization(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        if (!assignmentRepository.findByDraftId(draftId).isEmpty()) {
            throw new IllegalArgumentException(
                    "Asynchronous generation can only start from a new draft without existing placements.");
        }
        ScheduleOptimizationRun run = new ScheduleOptimizationRun();
        run.setDraft(draft);
        run.setStatus(ScheduleRunStatus.RUNNING);
        run.setStartedAt(LocalDateTime.now());
        run = runRepository.save(run);
        addLog(run, "STARTED", "One-click timetable generation started; the solver is running.");
        draft.setStatus(ScheduleDraftStatus.OPTIMIZING);
        draft.touch();
        draftRepository.save(draft);
        return toRunResponse(run);
    }

    @Transactional
    public ScheduleOptimizationRunResponse completeFreshOptimization(Long draftId, Long runId) {
        ScheduleDraft draft = requireDraft(draftId);
        ScheduleOptimizationRun run = requireRun(runId);
        if (!run.getDraft().getId().equals(draftId) || run.getStatus() != ScheduleRunStatus.RUNNING) {
            throw new IllegalArgumentException("The selected generation run is not active for this draft.");
        }

        GenerateTimetableRequest request = new GenerateTimetableRequest();
        request.setSemesterId(draft.getSemester().getId());
        request.setAcademicYear(draft.getAcademicYear());
        request.setSectionIds(draft.getSections().stream().map(Section::getId).toList());
        TimetableSolverService.DraftSolveResult result = solverService.generateDraft(request, draft);
        applySolverResult(draft, run, result, List.of());
        return toRunResponse(runRepository.save(run));
    }

    @Transactional
    public void failFreshOptimization(Long draftId, Long runId, String failureDetails) {
        ScheduleDraft draft = requireDraft(draftId);
        ScheduleOptimizationRun run = requireRun(runId);
        if (!run.getDraft().getId().equals(draftId) || run.getStatus() != ScheduleRunStatus.RUNNING) {
            throw new IllegalArgumentException("The selected generation run is not active for this draft.");
        }
        run.setStatus(ScheduleRunStatus.FAILED);
        run.setEndedAt(LocalDateTime.now());
        run.setFailureDetails(failureDetails);
        draft.setStatus(ScheduleDraftStatus.DRAFT);
        draft.touch();
        addLog(run, "FAILED", failureDetails);
        runRepository.save(run);
        draftRepository.save(draft);
    }

    private void applySolverResult(
            ScheduleDraft draft,
            ScheduleOptimizationRun run,
            TimetableSolverService.DraftSolveResult result,
            List<DraftAssignment> before) {
        run.setEndedAt(LocalDateTime.now());
        run.setSolverStatus(result.solverStatus());
        run.setBranches(result.branches());
        run.setSolverConflicts(result.conflicts());
        run.setObjectiveValue(result.objectiveValue());
        run.setElapsedSeconds(result.elapsedSeconds());
        run.setPlacedRequirements(result.assignments().size());
        run.setUnplacedRequirements(Math.max(0, result.requiredRequirements() - result.assignments().size()));
        if (result.failureDetails() != null) {
            run.setStatus(ScheduleRunStatus.FAILED);
            run.setFailureDetails(result.failureDetails());
            restoreSnapshots(draft, toSnapshots(before));
            draft.setStatus(ScheduleDraftStatus.DRAFT);
            addLog(run, "FAILED", result.failureDetails());
            return;
        }
        run.setStatus(ScheduleRunStatus.COMPLETED);
        draft.setStatus(ScheduleDraftStatus.READY_FOR_VALIDATION);
        addLog(run, "COMPLETED", "Solver returned " + result.assignments().size()
                + " placements for " + result.requiredRequirements() + " required units.");
        recordOperation(draft, "OPTIMIZE", before);
        draft.setStatus(ScheduleDraftStatus.READY_FOR_VALIDATION);
    }

    @Transactional(readOnly = true)
    public List<ScheduleOptimizationRunResponse> getRuns(Long draftId) {
        requireDraft(draftId);
        return runRepository.findByDraftIdOrderByIdDesc(draftId).stream()
                .map(ScheduleDraftService::toRunResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleSolverLogResponse> getRunLogs(Long runId) {
        requireRun(runId);
        return logRepository.findByRunIdOrderByIdDesc(runId, PageRequest.of(0, 100)).stream()
                .map(log -> new ScheduleSolverLogResponse(
                        log.getId(), runId, log.getEventType(), log.getMessage(), log.getCreatedAt()))
                .toList();
    }

    @Transactional
    public ScheduleValidationResponse validate(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        ScheduleValidationResponse response = validateState(draft, assignmentRepository.findByDraftId(draftId));
        draft.setStatus(response.valid()
                ? ScheduleDraftStatus.VALIDATED
                : ScheduleDraftStatus.READY_FOR_VALIDATION);
        draft.touch();
        draftRepository.save(draft);
        return response;
    }

    @Transactional
    public ScheduleDraftResponse publish(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> assignments = assignmentRepository.findByDraftId(draftId);
        ScheduleValidationResponse validation = validateState(draft, assignments);
        if (!validation.valid()) {
            throw new IllegalArgumentException("Cannot publish an incomplete or conflicting draft. Validate and resolve all issues first.");
        }
        Timetable timetable = new Timetable();
        timetable.setAcademicYear(draft.getAcademicYear());
        timetable.setSemester("Semester " + draft.getSemester().getSemesterNumber());
        timetable.setAcademicTerm(draft.getSemester());
        timetable.setName(draft.getName());
        timetable.setDescription(draft.getDescription());
        timetable.setSections(new LinkedHashSet<>(draft.getSections()));
        timetableVersioningService.preparePublication(timetable);
        timetable = timetableRepository.save(timetable);
        List<TimetableEntry> entries = new ArrayList<>();
        for (DraftAssignment assignment : assignments) {
            TimetableEntry entry = new TimetableEntry();
            entry.setTimetable(timetable);
            entry.setSection(assignment.getRequirement().getSection());
            entry.setSubject(assignment.getRequirement().getSubject());
            entry.setFaculty(assignment.getFaculty());
            entry.setRoom(assignment.getRoom());
            entry.setTimeSlot(assignment.getTimeSlot());
            entry.setDurationPeriods(assignment.getDurationPeriods());
            entry.setSessionType(assignment.getRequirement().getSubject().getSubjectType());
            entry.setAssignmentSource(AssignmentSource.SCHEDULER);
            entry.setLocked(assignment.isLocked());
            entries.add(entry);
        }
        timetableEntryRepository.saveAll(entries);
        draft.setCommittedTimetable(timetable);
        draft.setStatus(ScheduleDraftStatus.COMMITTED);
        draft.touch();
        return toDraftResponse(draftRepository.save(draft));
    }

    private static List<RevisionSeed> groupLegacySessions(List<TimetableEntry> entries) {
        List<TimetableEntry> sorted = entries.stream()
                .sorted(java.util.Comparator
                        .comparing((TimetableEntry entry) -> entry.getSection().getId())
                        .thenComparing(entry -> entry.getSubject().getId())
                        .thenComparing(entry -> entry.getTimeSlot().getDayOfWeek())
                        .thenComparing(entry -> entry.getTimeSlot().getPeriodNumber()))
                .toList();
        Set<Long> consumed = new HashSet<>();
        List<RevisionSeed> seeds = new ArrayList<>();
        for (TimetableEntry first : sorted) {
            if (consumed.contains(first.getId())) continue;
            consumed.add(first.getId());
            int duration = first.getDurationPeriods();
            int expectedDuration = first.getSubject().getSessionDurationPeriods() == null
                    ? 1 : first.getSubject().getSessionDurationPeriods();
            if (duration == 1 && expectedDuration > 1) {
                int count = 1;
                int nextPeriod = first.getTimeSlot().getPeriodNumber() + 1;
                List<TimetableEntry> groupedRows = new ArrayList<>();
                while (count < expectedDuration) {
                    final int requiredPeriod = nextPeriod;
                    TimetableEntry next = sorted.stream()
                            .filter(entry -> !consumed.contains(entry.getId()))
                            .filter(entry -> groupedRows.stream()
                                    .noneMatch(grouped -> grouped.getId().equals(entry.getId())))
                            .filter(entry -> entry.getSection().getId().equals(first.getSection().getId()))
                            .filter(entry -> entry.getSubject().getId().equals(first.getSubject().getId()))
                            .filter(entry -> entry.getFaculty().getId().equals(first.getFaculty().getId()))
                            .filter(entry -> entry.getRoom().getId().equals(first.getRoom().getId()))
                            .filter(entry -> entry.getTimeSlot().getDayOfWeek()
                                    .equalsIgnoreCase(first.getTimeSlot().getDayOfWeek()))
                            .filter(entry -> entry.getTimeSlot().getPeriodNumber() == requiredPeriod)
                            .findFirst()
                            .orElse(null);
                    if (next == null) break;
                    groupedRows.add(next);
                    count++;
                    nextPeriod++;
                }
                if (count == expectedDuration) {
                    duration = expectedDuration;
                    groupedRows.forEach(entry -> consumed.add(entry.getId()));
                }
            }
            seeds.add(new RevisionSeed(first, duration));
        }
        return seeds;
    }

    @Transactional
    public void reset(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        List<DraftAssignment> before = assignmentRepository.findByDraftId(draftId);
        assignmentRepository.deleteAll(before);
        assignmentRepository.flush();
        draft.setStatus(ScheduleDraftStatus.DRAFT);
        recordOperation(draft, "RESET", before);
    }

    @Transactional
    public void undo(Long draftId) {
        ScheduleDraft draft = requireEditableDraft(draftId);
        ScheduleOperation operation = operationRepository
                .findFirstByDraftIdAndUndoneFalseOrderByIdDesc(draftId)
                .orElseThrow(() -> new IllegalArgumentException("There is no scheduling operation to undo."));
        try {
            List<AssignmentSnapshot> previous = fromSnapshotText(operation.getPreviousState());
            assignmentRepository.deleteAll(assignmentRepository.findByDraftId(draftId));
            assignmentRepository.flush();
            restoreSnapshots(draft, previous);
            operation.setUndone(true);
            operation.setUndoneAt(LocalDateTime.now());
            operationRepository.save(operation);
            draft.setStatus(ScheduleDraftStatus.DRAFT);
            draft.touch();
            draftRepository.save(draft);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not restore the previous draft state.", exception);
        }
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long draftId) {
        requireDraft(draftId);
        StringBuilder csv = new StringBuilder(
                "Day,Period,Start,End,Section,Subject Code,Subject,Faculty,Room,Duration\r\n");
        for (DraftAssignmentResponse assignment : getAssignments(draftId)) {
            csv.append(csv(assignment.dayOfWeek())).append(',')
                    .append(assignment.periodNumber()).append(',')
                    .append(csv(assignment.startTime())).append(',')
                    .append(csv(assignment.endTime())).append(',')
                    .append(csv(assignment.sectionName())).append(',')
                    .append(csv(assignment.subjectCode())).append(',')
                    .append(csv(assignment.subjectName())).append(',')
                    .append(csv(assignment.facultyName())).append(',')
                    .append(csv(assignment.roomName())).append(',')
                    .append(assignment.durationPeriods()).append("\r\n");
        }
        return csv.toString();
    }

    private ScheduleValidationResponse validateState(ScheduleDraft draft, List<DraftAssignment> assignments) {
        List<UnassignedRequirementResponse> unassigned = getUnassigned(draft, assignments);
        List<ScheduleConflictResponse> conflicts = findConflicts(assignments);
        for (DraftAssignment assignment : assignments) {
            try {
                validatePlacement(assignment, List.of(), assignment.getId());
            } catch (IllegalArgumentException exception) {
                conflicts.add(new ScheduleConflictResponse(
                        "PLACEMENT_RULE", "HARD", exception.getMessage(), List.of(assignment.getId())));
            }
        }
        return new ScheduleValidationResponse(
                !assignments.isEmpty() && unassigned.isEmpty() && conflicts.isEmpty(),
                assignments.size() + unassigned.size(),
                assignments.size(),
                unassigned.size(),
                conflicts.size(),
                unassigned,
                conflicts);
    }

    private List<UnassignedRequirementResponse> getUnassigned(
            ScheduleDraft draft, List<DraftAssignment> assignments) {
        Set<String> assigned = new HashSet<>();
        assignments.forEach(item -> assigned.add(unitKey(item.getRequirement().getId(), item.getUnitIndex())));
        List<UnassignedRequirementResponse> result = new ArrayList<>();
        List<SectionSubject> requirements = assignedUnitsFor(draft);
        java.util.Map<Long, Integer> periodsPerSection = new java.util.HashMap<>();
        requirements.forEach(requirement -> periodsPerSection.merge(
                requirement.getSection().getId(),
                requirement.getWeeklyPeriods() == null ? 0 : requirement.getWeeklyPeriods(),
                Integer::sum));
        int configuredTimeSlots = timeSlotRepository.findAll().size();
        for (SectionSubject requirement : requirements) {
            int count = unitCount(requirement);
            for (int unit = 0; unit < count; unit++) {
                if (!assigned.contains(unitKey(requirement.getId(), unit))) {
                    boolean eligible = eligibleFaculty(requirement).stream()
                            .anyMatch(item -> item.getStatus() == FacultyStatus.ACTIVE);
                    List<String> reasons = new ArrayList<>();
                    if (!eligible) {
                        reasons.add("No active eligible faculty is configured.");
                    }
                    int requiredPeriods = periodsPerSection.get(requirement.getSection().getId());
                    if (requiredPeriods > configuredTimeSlots) {
                        reasons.add("This section requires " + requiredPeriods
                                + " weekly periods, but only " + configuredTimeSlots
                                + " weekly time slots are configured.");
                    }
                    if (reasons.isEmpty()) {
                        reasons.add("No conflict-free faculty, room, and period combination is available.");
                    }
                    String reason = String.join(" ", reasons);
                    result.add(new UnassignedRequirementResponse(
                            requirement.getId(),
                            unit,
                            requirement.getSection().getId(),
                            requirement.getSection().getName(),
                            requirement.getSubject().getId(),
                            requirement.getSubject().getCode(),
                            requirement.getSubject().getName(),
                            requirement.getSubject().getSubjectType() == null
                                    ? "THEORY" : requirement.getSubject().getSubjectType().name(),
                            duration(requirement),
                            requirement.getWeeklyPeriods(),
                            reason));
                }
            }
        }
        return result;
    }

    private List<SectionSubject> assignedUnitsFor(ScheduleDraft draft) {
        return requirementRepository.findBySectionIdIn(
                draft.getSections().stream().map(Section::getId).toList());
    }

    private List<ScheduleConflictResponse> findConflicts(List<DraftAssignment> assignments) {
        List<ScheduleConflictResponse> conflicts = new ArrayList<>();
        for (int i = 0; i < assignments.size(); i++) {
            DraftAssignment first = assignments.get(i);
            for (int j = i + 1; j < assignments.size(); j++) {
                DraftAssignment second = assignments.get(j);
                if (!overlaps(first, second)) continue;
                List<Long> ids = List.of(first.getId(), second.getId());
                if (first.getRequirement().getSection().getId()
                        .equals(second.getRequirement().getSection().getId())) {
                    conflicts.add(new ScheduleConflictResponse(
                            "SECTION_OVERLAP", "HARD", "Section has overlapping assignments.", ids));
                }
                if (first.getFaculty().getId().equals(second.getFaculty().getId())) {
                    conflicts.add(new ScheduleConflictResponse(
                            "FACULTY_OVERLAP", "HARD", "Faculty member has overlapping assignments.", ids));
                }
                if (first.getRoom().getId().equals(second.getRoom().getId())) {
                    conflicts.add(new ScheduleConflictResponse(
                            "ROOM_OVERLAP", "HARD", "Room has overlapping assignments.", ids));
                }
            }
        }
        return conflicts;
    }

    private void validatePlacement(
            DraftAssignment candidate, List<DraftAssignment> current, Long excludedId) {
        Section section = candidate.getRequirement().getSection();
        Subject subject = candidate.getRequirement().getSubject();
        Faculty faculty = candidate.getFaculty();
        Room room = candidate.getRoom();
        if (faculty.getStatus() != FacultyStatus.ACTIVE) {
            throw new IllegalArgumentException("Inactive faculty cannot be assigned.");
        }
        if (eligibleFaculty(candidate.getRequirement()).stream()
                .noneMatch(item -> item.getId().equals(faculty.getId()))) {
            throw new IllegalArgumentException("The selected faculty member is not eligible for this subject.");
        }
        if (room.getStatus() != null && room.getStatus() != RoomStatus.ACTIVE) {
            throw new IllegalArgumentException("Inactive rooms cannot be assigned.");
        }

        if (!TimetableSolverService.isRoomSuitableForSubject(
                room, subject, section.getStudentCount(), candidate.getDurationPeriods())) {
            throw new IllegalArgumentException(
                    "The selected room does not meet the section capacity, subject type, or equipment requirements.");
        }
        for (int offset = 0; offset < candidate.getDurationPeriods(); offset++) {
            int period = candidate.getTimeSlot().getPeriodNumber() + offset;
            TimeSlot slot = timeSlotRepository.findAll().stream()
                    .filter(item -> item.getDayOfWeek().equalsIgnoreCase(candidate.getTimeSlot().getDayOfWeek())
                            && item.getPeriodNumber() == period)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "The selected placement does not have consecutive configured periods."));
            validateInstitutionalWindow(slot);
            facultyAvailabilityService.validateScheduling(faculty, slot, candidate.getDraft().getSemester().getId());
            facilityBlackoutService.validateRoomAssignment(
                    room, slot, candidate.getDraft().getSemester().getId());
        }
        for (DraftAssignment existing : current) {
            if (excludedId != null && excludedId.equals(existing.getId())) continue;
            if (!overlaps(candidate, existing)) continue;
            if (section.getId().equals(existing.getRequirement().getSection().getId())) {
                throw new IllegalArgumentException("The section is already scheduled during this period.");
            }
            if (faculty.getId().equals(existing.getFaculty().getId())) {
                throw new IllegalArgumentException("The faculty member is already scheduled during this period.");
            }
            if (room.getId().equals(existing.getRoom().getId())) {
                throw new IllegalArgumentException("The room is already scheduled during this period.");
            }
        }
        Set<Long> selectedSectionIds = candidate.getDraft().getSections().stream()
                .map(Section::getId)
                .collect(java.util.stream.Collectors.toSet());
        List<TimetableEntry> fixedCommitments = timetableEntryRepository
                .findActivePublishedEntriesByAcademicYear(
                        candidate.getDraft().getAcademicYear(), TimetableStatus.PUBLISHED)
                .stream()
                .filter(entry -> !selectedSectionIds.contains(entry.getSection().getId()))
                .toList();
        for (TimetableEntry commitment : fixedCommitments) {
            if (!overlaps(candidate, commitment)) continue;
            if (faculty.getId().equals(commitment.getFaculty().getId())) {
                throw new IllegalArgumentException(
                        "The selected faculty member is committed to another published section during this period.");
            }
            if (room.getId().equals(commitment.getRoom().getId())) {
                throw new IllegalArgumentException(
                        "The selected room is committed to another published section during this period.");
            }
        }
    }

    private List<Faculty> eligibleFaculty(SectionSubject requirement) {
        List<FacultyTeachingAssignment> scopedAssignments =
                facultyTeachingAssignmentRepository.findBySectionSubjectId(requirement.getId());
        if (!scopedAssignments.isEmpty()) {
            return scopedAssignments.stream().map(FacultyTeachingAssignment::getFaculty).toList();
        }
        return facultySubjectRepository.findBySubjectId(requirement.getSubject().getId()).stream()
                .map(FacultySubject::getFaculty).toList();
    }

    private boolean isRoomAvailableForReadiness(
            Room room,
            TimeSlot start,
            int duration,
            List<TimeSlot> slots,
            List<FacilityBlackout> blackouts,
            List<TimetableEntry> fixedCommitments) {
        if (TimetableSolverService.hasExternalResourceConflict(
                fixedCommitments, null, room.getId(), start, duration)) {
            return false;
        }
        for (int offset = 0; offset < duration; offset++) {
            int period = start.getPeriodNumber() + offset;
            TimeSlot occupied = slots.stream()
                    .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                            && slot.getPeriodNumber() == period)
                    .findFirst()
                    .orElse(null);
            if (occupied == null || facilityBlackoutService.isBlocked(blackouts, room.getId(), occupied)) {
                return false;
            }
        }
        return true;
    }

    private static ScheduleReadinessIssue readinessIssue(
            String code, String message, Section section, Subject subject) {
        return new ScheduleReadinessIssue(
                code,
                message,
                section == null ? null : section.getId(),
                section == null ? null : section.getName(),
                subject == null ? null : subject.getId(),
                subject == null ? null : subject.getCode());
    }

    private boolean overlaps(DraftAssignment first, DraftAssignment second) {
        if (!first.getTimeSlot().getDayOfWeek().equalsIgnoreCase(second.getTimeSlot().getDayOfWeek())) {
            return false;
        }
        int firstStart = first.getTimeSlot().getPeriodNumber();
        int secondStart = second.getTimeSlot().getPeriodNumber();
        return firstStart < secondStart + second.getDurationPeriods()
                && secondStart < firstStart + first.getDurationPeriods();
    }

    private static boolean overlaps(DraftAssignment assignment, TimetableEntry entry) {
        if (!assignment.getTimeSlot().getDayOfWeek()
                .equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())) {
            return false;
        }
        int assignmentStart = assignment.getTimeSlot().getPeriodNumber();
        int entryStart = entry.getTimeSlot().getPeriodNumber();
        return assignmentStart < entryStart + entry.getDurationPeriods()
                && entryStart < assignmentStart + assignment.getDurationPeriods();
    }

    private void validateInstitutionalWindow(TimeSlot slot) {
        SchedulingConstraintConfig config = constraintService.getCurrent();
        DayOfWeek day;
        try {
            day = DayOfWeek.valueOf(slot.getDayOfWeek().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("The selected time slot has an unsupported weekday.");
        }
        LocalTime start = parseTime(slot.getStartTime());
        LocalTime end = parseTime(slot.getEndTime());
        if (!config.getWorkingDays().contains(day)
                || start.isBefore(config.getWorkingStart())
                || end.isAfter(config.getWorkingEnd())) {
            throw new IllegalArgumentException("The selected time slot is outside configured institutional hours.");
        }
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException exception) {
            try {
                return LocalTime.parse(value, DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US));
            } catch (DateTimeParseException invalidTime) {
                throw new IllegalArgumentException("The selected time slot has an invalid time range.", invalidTime);
            }
        }
    }

    private DraftAssignment newAssignment(
            ScheduleDraft draft, SectionSubject requirement, DraftAssignmentRequest request) {
        DraftAssignment assignment = new DraftAssignment();
        assignment.setDraft(draft);
        assignment.setRequirement(requirement);
        assignment.setUnitIndex(request.unitIndex());
        assignment.setFaculty(requireFaculty(request.facultyId()));
        assignment.setRoom(requireRoom(request.roomId()));
        assignment.setTimeSlot(requireTimeSlot(request.timeSlotId()));
        assignment.setDurationPeriods(duration(requirement));
        assignment.setLocked(Boolean.TRUE.equals(request.locked()));
        assignment.setPlacementSource("MANUAL");
        return assignment;
    }

    private void recordOperation(ScheduleDraft draft, String type, List<DraftAssignment> before) {
        try {
            ScheduleOperation operation = new ScheduleOperation();
            operation.setDraft(draft);
            operation.setOperationType(type);
            operation.setPreviousState(toSnapshotText(toSnapshots(before)));
            operation.setNewState(toSnapshotText(toSnapshots(
                    assignmentRepository.findByDraftId(draft.getId()))));
            operationRepository.save(operation);
            draft.setStatus(ScheduleDraftStatus.DRAFT);
            draft.touch();
            draftRepository.save(draft);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not record the scheduling operation.", exception);
        }
    }

    private List<AssignmentSnapshot> toSnapshots(List<DraftAssignment> assignments) {
        return assignments.stream().map(item -> new AssignmentSnapshot(
                item.getRequirement().getId(),
                item.getUnitIndex(),
                item.getFaculty().getId(),
                item.getRoom().getId(),
                item.getTimeSlot().getId(),
                item.getDurationPeriods(),
                item.isLocked(),
                item.getPlacementSource())).toList();
    }

    private static String toSnapshotText(List<AssignmentSnapshot> snapshots) {
        return snapshots.stream()
                .map(item -> item.requirementId() + "," + item.unitIndex() + "," + item.facultyId()
                        + "," + item.roomId() + "," + item.timeSlotId() + "," + item.durationPeriods()
                        + "," + item.locked() + "," + item.placementSource())
                .collect(java.util.stream.Collectors.joining(";"));
    }

    private static List<AssignmentSnapshot> fromSnapshotText(String value) {
        if (value == null || value.isBlank()) return List.of();
        return java.util.Arrays.stream(value.split(";"))
                .map(row -> {
                    String[] fields = row.split(",", -1);
                    if (fields.length != 8) {
                        throw new IllegalArgumentException("Invalid stored schedule operation snapshot.");
                    }
                    return new AssignmentSnapshot(
                            Long.parseLong(fields[0]),
                            Integer.parseInt(fields[1]),
                            Long.parseLong(fields[2]),
                            Long.parseLong(fields[3]),
                            Long.parseLong(fields[4]),
                            Integer.parseInt(fields[5]),
                            Boolean.parseBoolean(fields[6]),
                            fields[7]);
                })
                .toList();
    }

    private void restoreSnapshots(ScheduleDraft draft, List<AssignmentSnapshot> snapshots) {
        for (AssignmentSnapshot snapshot : snapshots) {
            DraftAssignment assignment = new DraftAssignment();
            assignment.setDraft(draft);
            assignment.setRequirement(requirementRepository.findById(snapshot.requirementId())
                    .orElseThrow(() -> new ResourceNotFoundException("A previous requirement no longer exists.")));
            assignment.setUnitIndex(snapshot.unitIndex());
            assignment.setFaculty(requireFaculty(snapshot.facultyId()));
            assignment.setRoom(requireRoom(snapshot.roomId()));
            assignment.setTimeSlot(requireTimeSlot(snapshot.timeSlotId()));
            assignment.setDurationPeriods(snapshot.durationPeriods());
            assignment.setLocked(snapshot.locked());
            assignment.setPlacementSource(snapshot.placementSource());
            assignmentRepository.save(assignment);
        }
    }

    private void addLog(ScheduleOptimizationRun run, String eventType, String message) {
        ScheduleSolverLog log = new ScheduleSolverLog();
        log.setRun(run);
        log.setEventType(eventType);
        log.setMessage(message);
        logRepository.save(log);
    }

    private ScheduleDraft requireDraft(Long id) {
        return draftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule draft not found with id: " + id));
    }

    private ScheduleDraft requireEditableDraft(Long id) {
        ScheduleDraft draft = requireDraft(id);
        if (draft.getStatus() == ScheduleDraftStatus.COMMITTED
                || draft.getStatus() == ScheduleDraftStatus.DISCARDED) {
            throw new IllegalArgumentException("A committed or discarded draft cannot be changed.");
        }
        if (draft.getStatus() == ScheduleDraftStatus.OPTIMIZING) {
            throw new IllegalArgumentException("A draft cannot be changed while an optimization run is in progress.");
        }
        return draft;
    }

    private ScheduleOptimizationRun requireRun(Long id) {
        return runRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Optimization run not found with id: " + id));
    }

    private SectionSubject requireRequirement(ScheduleDraft draft, Long requirementId) {
        SectionSubject requirement = requirementRepository.findById(requirementId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Section-subject requirement not found with id: " + requirementId));
        if (draft.getSections().stream().noneMatch(
                section -> section.getId().equals(requirement.getSection().getId()))) {
            throw new IllegalArgumentException("The requirement is outside the selected draft sections.");
        }
        return requirement;
    }

    private void validateUnitIndex(SectionSubject requirement, Integer unitIndex) {
        if (unitIndex == null || unitIndex < 0 || unitIndex >= unitCount(requirement)) {
            throw new IllegalArgumentException("The requirement unit index is outside the configured weekly load.");
        }
    }

    private int unitCount(SectionSubject requirement) {
        int periods = requirement.getWeeklyPeriods();
        int duration = duration(requirement);
        if (duration > 1 && periods % duration != 0) {
            throw new IllegalArgumentException("Weekly periods for " + requirement.getSubject().getCode()
                    + " must be divisible by its session duration.");
        }
        return duration > 1 ? periods / duration : periods;
    }

    private static int duration(SectionSubject requirement) {
        Integer sessionDuration = requirement.getSubject().getSessionDurationPeriods();
        return sessionDuration == null ? 1 : sessionDuration;
    }

    private static String unitKey(Long requirementId, Integer unitIndex) {
        return requirementId + ":" + unitIndex;
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private Faculty requireFaculty(Long id) {
        return facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with id: " + id));
    }

    private Room requireRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    private TimeSlot requireTimeSlot(Long id) {
        return timeSlotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Time slot not found with id: " + id));
    }

    private ScheduleDraftResponse toDraftResponse(ScheduleDraft draft) {
        String program = draft.getSemester().getProgram().getName();
        String label = "Semester " + draft.getSemester().getSemesterNumber()
                + (program == null ? "" : " • " + program);
        return new ScheduleDraftResponse(
                draft.getId(),
                draft.getName(),
                draft.getDescription(),
                draft.getSemester().getId(),
                label,
                draft.getAcademicYear(),
                draft.getSections().stream().map(Section::getId).toList(),
                draft.getStatus(),
                draft.getVersion(),
                draft.getCommittedTimetable() == null ? null : draft.getCommittedTimetable().getId(),
                draft.getCreatedAt(),
                draft.getUpdatedAt());
    }

    private DraftAssignmentResponse toAssignmentResponse(DraftAssignment assignment) {
        Section section = assignment.getRequirement().getSection();
        Subject subject = assignment.getRequirement().getSubject();
        TimeSlot slot = assignment.getTimeSlot();
        return new DraftAssignmentResponse(
                assignment.getId(),
                assignment.getRequirement().getId(),
                assignment.getUnitIndex(),
                section.getId(),
                section.getName(),
                subject.getId(),
                subject.getCode(),
                subject.getName(),
                subject.getSubjectType() == null ? "THEORY" : subject.getSubjectType().name(),
                assignment.getFaculty().getId(),
                assignment.getFaculty().getName(),
                assignment.getRoom().getId(),
                assignment.getRoom().getName(),
                slot.getId(),
                slot.getDayOfWeek(),
                slot.getPeriodNumber(),
                slot.getStartTime(),
                slot.getEndTime(),
                assignment.getDurationPeriods(),
                assignment.isLocked(),
                assignment.getPlacementSource(),
                assignment.getUpdatedAt());
    }

    private static ScheduleOptimizationRunResponse toRunResponse(ScheduleOptimizationRun run) {
        return new ScheduleOptimizationRunResponse(
                run.getId(),
                run.getDraft().getId(),
                run.getStatus(),
                run.getAlgorithmName(),
                run.getSolverStatus(),
                run.getStartedAt(),
                run.getEndedAt(),
                run.getEvaluations(),
                run.getBranches(),
                run.getSolverConflicts(),
                run.getObjectiveValue(),
                run.getElapsedSeconds(),
                run.getPlacedRequirements(),
                run.getUnplacedRequirements(),
                run.getFailureDetails());
    }
}
