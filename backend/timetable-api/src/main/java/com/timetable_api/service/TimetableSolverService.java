package com.timetable_api.service;

import com.google.ortools.Loader;
import com.google.ortools.sat.*;
import com.google.ortools.util.Domain;
import com.timetable_api.dto.request.GenerateTimetableRequest;
import com.timetable_api.dto.response.GenerateTimetableResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.entity.*;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.*;
import com.timetable_api.mapper.TimetableEntryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyAvailabilityType;
import com.timetable_api.repository.FacultyAvailabilityRepository;

@Service
public class TimetableSolverService {
    private record PlacementChoice(
            int unitIndex,
            int facultyIndex,
            int slotIndex,
            int duration,
            Long sectionId,
            long workloadMinutes,
            BoolVar active) {}
    private record SoftPenalty(BoolVar variable, int weight) {}
    private record LessonUnit(
            SectionSubject requirement,
            Section section,
            Subject subject,
            int duration,
            int requirementUnitIndex,
            int unitIndex) {}

    public record DraftSolveResult(
            List<DraftAssignment> assignments,
            String solverStatus,
            long branches,
            long conflicts,
            double objectiveValue,
            double elapsedSeconds,
            int requiredRequirements,
            String failureDetails) {}

    private record SolverResult(
            GenerateTimetableResponse legacyResponse,
            DraftSolveResult draftResult) {}

    private final SectionRepository sectionRepository;
    private final SectionSubjectRepository sectionSubjectRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyTeachingAssignmentRepository facultyTeachingAssignmentRepository;
    private final FacultyAvailabilityRepository facultyAvailabilityRepository;
    private final FacultyRepository facultyRepository;
    private final RoomRepository roomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TimetableVersioningService timetableVersioningService;
    private final DraftAssignmentRepository draftAssignmentRepository;
    private final SemesterRepository semesterRepository;
    private final FacilityBlackoutService facilityBlackoutService;
    private final SchedulingConstraintService constraintService;

    public TimetableSolverService(SectionRepository sectionRepository,
                                  SectionSubjectRepository sectionSubjectRepository,
                                  FacultySubjectRepository facultySubjectRepository,
                                  FacultyTeachingAssignmentRepository facultyTeachingAssignmentRepository,
                                  FacultyAvailabilityRepository facultyAvailabilityRepository,
                                  FacultyRepository facultyRepository,
                                  RoomRepository roomRepository,
                                  TimeSlotRepository timeSlotRepository,
                                  TimetableRepository timetableRepository,
                                  TimetableEntryRepository timetableEntryRepository,
                                  TimetableVersioningService timetableVersioningService,
                                  DraftAssignmentRepository draftAssignmentRepository,
                                  SemesterRepository semesterRepository,
                                  FacilityBlackoutService facilityBlackoutService,
                                  SchedulingConstraintService constraintService) {
        this.sectionRepository = sectionRepository;
        this.sectionSubjectRepository = sectionSubjectRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.facultyTeachingAssignmentRepository = facultyTeachingAssignmentRepository;
        this.facultyAvailabilityRepository = facultyAvailabilityRepository;
        this.facultyRepository = facultyRepository;
        this.roomRepository = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.timetableRepository = timetableRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.timetableVersioningService = timetableVersioningService;
        this.draftAssignmentRepository = draftAssignmentRepository;
        this.semesterRepository = semesterRepository;
        this.facilityBlackoutService = facilityBlackoutService;
        this.constraintService = constraintService;
    }

    @Transactional
    public GenerateTimetableResponse generate(GenerateTimetableRequest request) {
        return solve(request, null).legacyResponse();
    }

    @Transactional
    public DraftSolveResult generateDraft(GenerateTimetableRequest request, ScheduleDraft draft) {
        try {
            return solve(request, draft).draftResult();
        } catch (IllegalArgumentException exception) {
            int required = sectionSubjectRepository.findBySectionIdIn(request.getSectionIds()).stream()
                    .mapToInt(assignment -> {
                        int duration = assignment.getSubject().getSessionDurationPeriods() == null
                                ? 1 : assignment.getSubject().getSessionDurationPeriods();
                        return duration > 1
                                ? assignment.getWeeklyPeriods() / duration
                                : assignment.getWeeklyPeriods();
                    })
                    .sum();
            return new DraftSolveResult(
                    List.of(), "INFEASIBLE", 0, 0, 0, 0, required, exception.getMessage());
        }
    }

    private SolverResult solve(GenerateTimetableRequest request, ScheduleDraft draft) {
        Semester semester = semesterRepository.findById(request.getSemesterId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Semester not found with id: " + request.getSemesterId()));
        SchedulingConstraintConfig constraints = constraintService.getCurrent();
        List<Section> sections = sectionRepository.findAllById(request.getSectionIds());
        if (sections.size() != request.getSectionIds().size()) {
            throw new ResourceNotFoundException("One or more sections were not found.");
        }
        if (sections.stream().anyMatch(section ->
                !section.getSemester().getId().equals(semester.getId()))) {
            throw new IllegalArgumentException("Every selected section must belong to the selected semester.");
        }
        if (sections.stream().anyMatch(section ->
                section.getStudentCount() == null || section.getStudentCount() < 1)) {
            throw new IllegalArgumentException(
                    "Enter a positive student count for every selected section before generating its timetable.");
        }

        List<SectionSubject> assignments = sectionSubjectRepository.findBySectionIdIn(request.getSectionIds());
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("No subjects have been assigned to the selected sections.");
        }

        List<TimeSlot> slots = timeSlotRepository.findAll();
        slots = new ArrayList<>(slots.stream()
                .filter(slot -> isConfiguredWorkingSlot(slot, constraints))
                .toList());
        slots.sort(Comparator.comparing(TimeSlot::getDayOfWeek)
                .thenComparing(TimeSlot::getPeriodNumber));
        List<Room> rooms = roomRepository.findAll().stream()
                .filter(room -> room.getStatus() == null || room.getStatus() == RoomStatus.ACTIVE)
                .toList();
        Set<Long> selectedSectionIds = sections.stream().map(Section::getId)
                .collect(java.util.stream.Collectors.toSet());
        List<TimetableEntry> fixedCommitments = timetableEntryRepository
                .findActivePublishedEntriesByAcademicYear(request.getAcademicYear(), TimetableStatus.PUBLISHED)
                .stream()
                .filter(entry -> !selectedSectionIds.contains(entry.getSection().getId()))
                .toList();
        List<FacilityBlackout> activeBlackouts = facilityBlackoutService.getApplicable(semester.getId());
        List<Faculty> allFaculty = facultyRepository.findAll();
        Map<Long, List<FacultyAvailability>> availabilityByFaculty = new HashMap<>();
        for (FacultyAvailability availability : facultyAvailabilityRepository.findAll()) {
            if (availability.getSemester() != null
                    && !availability.getSemester().getId().equals(semester.getId())) {
                continue;
            }
            availabilityByFaculty.computeIfAbsent(availability.getFaculty().getId(), key -> new ArrayList<>())
                    .add(availability);
        }
        Map<Long, List<Faculty>> scopedFacultyByRequirement = new HashMap<>();
        Map<Long, List<Faculty>> facultyBySubject = new HashMap<>();
        for (SectionSubject assignment : assignments) {
            List<FacultyTeachingAssignment> scopedAssignments =
                    facultyTeachingAssignmentRepository.findBySectionSubjectId(assignment.getId());
            if (!scopedAssignments.isEmpty()) {
                scopedFacultyByRequirement.put(assignment.getId(), scopedAssignments.stream()
                        .map(FacultyTeachingAssignment::getFaculty).toList());
            }
            facultyBySubject.computeIfAbsent(assignment.getSubject().getId(), subjectId ->
                    facultySubjectRepository.findBySubjectId(subjectId).stream()
                            .map(FacultySubject::getFaculty).toList());
        }
        if (slots.isEmpty() || rooms.isEmpty()) {
            throw new IllegalArgumentException("At least one time slot and room are required.");
        }

        Loader.loadNativeLibraries();
        CpModel model = new CpModel();

        List<LessonUnit> units = new ArrayList<>();
        List<PlacementChoice> placementChoices = new ArrayList<>();
        List<IntVar> preferencePenaltyVars = new ArrayList<>();
        List<SoftPenalty> softPenalties = new ArrayList<>();
        List<BoolVar> unassignedVars = new ArrayList<>();
        long maximumPreferencePenalty = 0;
        int unitIndex = 0;
        for (SectionSubject assignment : assignments) {
            Subject subject = assignment.getSubject();
            int periods = assignment.getWeeklyPeriods();
            if (periods < 1) {
                throw new IllegalArgumentException(
                        "A positive weekly-period requirement is required for " + subject.getCode() + ".");
            }
            int duration = subject.getSessionDurationPeriods() == null ? 1 : subject.getSessionDurationPeriods();
            if (duration > 1 && periods % duration != 0) {
                throw new IllegalArgumentException("Weekly periods for " + subject.getCode()
                        + " must be divisible by its session duration.");
            }
            int unitCount = duration > 1 ? periods / duration : periods;
            for (int i = 0; i < unitCount; i++) {
                units.add(new LessonUnit(assignment, assignment.getSection(), subject, duration, i, unitIndex++));
            }
        }

        Map<Integer, IntVar> slotVars = new HashMap<>();
        Map<Integer, IntVar> facultyVars = new HashMap<>();
        Map<Integer, IntVar> roomVars = new HashMap<>();
        Map<Integer, BoolVar> scheduledVars = new HashMap<>();

        for (LessonUnit unit : units) {
            int u = unit.unitIndex();
            IntVar slotVar = model.newIntVar(0, slots.size() - 1, "slot_" + u);
            slotVars.put(u, slotVar);
            BoolVar scheduledVar = model.newBoolVar("scheduled_" + u);
            scheduledVars.put(u, scheduledVar);
            BoolVar unassignedVar = model.newBoolVar("unassigned_" + u);
            model.addEquality(LinearExpr.sum(new IntVar[]{scheduledVar, unassignedVar}), 1);
            unassignedVars.add(unassignedVar);

            List<Faculty> eligible = scopedFacultyByRequirement.get(unit.requirement().getId());
            if (eligible == null) {
                eligible = facultyBySubject.getOrDefault(unit.subject().getId(), List.of());
            }
            Set<Long> eligibleIds = eligible.stream().map(Faculty::getId).collect(java.util.stream.Collectors.toSet());
            List<Integer> eligibleIndexes = new ArrayList<>();
            for (int f = 0; f < allFaculty.size(); f++) {
                Faculty candidate = allFaculty.get(f);
                if (eligibleIds.contains(candidate.getId()) && candidate.getStatus() == FacultyStatus.ACTIVE) {
                    eligibleIndexes.add(f);
                }
            }
            IntVar facultyVar = model.newIntVar(0, Math.max(0, allFaculty.size() - 1), "faculty_" + u);
            List<long[]> facultySlotChoices = new ArrayList<>();
            for (int facultyIndex : eligibleIndexes) {
                Faculty candidate = allFaculty.get(facultyIndex);
                for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {
                    if (unit.duration() > 1 && !hasContiguousPeriods(slots, slots.get(slotIndex), unit.duration())) {
                        continue;
                    }
                    if (hasExternalResourceConflict(
                            fixedCommitments, candidate.getId(), null, slots.get(slotIndex), unit.duration())) {
                        continue;
                    }
                    if (isFacultyAvailable(slots.get(slotIndex), unit.duration(), slots,
                            availabilityByFaculty.getOrDefault(candidate.getId(), List.of()))
                            && isInstitutionalWindowAllowed(slots.get(slotIndex), unit.duration(), slots, constraints)) {
                        facultySlotChoices.add(new long[]{slotIndex, facultyIndex});
                    }
                }
            }
            List<long[]> facultyScheduleChoices = new ArrayList<>();
            List<long[]> weightedChoices = new ArrayList<>();
            List<IntVar> unitPlacements = new ArrayList<>();
            for (long[] choice : facultySlotChoices) {
                int slotIndex = (int) choice[0];
                int facultyIndex = (int) choice[1];
                Faculty candidate = allFaculty.get(facultyIndex);
                List<FacultyAvailability> preferences =
                        availabilityByFaculty.getOrDefault(candidate.getId(), List.of());
                int penalty = getSoftConstraintPenalty(
                        slots.get(slotIndex), unit.duration(), slots, preferences, constraints);
                facultyScheduleChoices.add(new long[]{slotIndex, facultyIndex, 1});
                weightedChoices.add(new long[]{slotIndex, facultyIndex, 1, penalty});

                BoolVar active = model.newBoolVar("placement_" + u + "_" + facultyIndex + "_" + slotIndex);
                model.addEquality(slotVar, slotIndex).onlyEnforceIf(active);
                model.addEquality(facultyVar, facultyIndex).onlyEnforceIf(active);
                model.addEquality(scheduledVar, 1).onlyEnforceIf(active);
                unitPlacements.add(active);
                placementChoices.add(new PlacementChoice(
                        u,
                        facultyIndex,
                        slotIndex,
                        unit.duration(),
                        unit.section().getId(),
                        sessionMinutes(slots.get(slotIndex), unit.duration(), slots),
                        active));
            }
            facultyScheduleChoices.add(new long[]{0, 0, 0});
            weightedChoices.add(new long[]{0, 0, 0, 0});
            model.addAllowedAssignments(new IntVar[]{slotVar, facultyVar, scheduledVar})
                    .addTuples(facultyScheduleChoices.toArray(long[][]::new));
            if (unitPlacements.isEmpty()) {
                model.addEquality(scheduledVar, 0);
            } else {
                model.addEquality(LinearExpr.sum(unitPlacements.toArray(IntVar[]::new)), scheduledVar);
            }
            int maximumUnitPenalty = weightedChoices.stream()
                    .mapToInt(choice -> (int) choice[3])
                    .max()
                    .orElse(0);
            maximumPreferencePenalty += maximumUnitPenalty;
            IntVar penaltyVar = model.newIntVar(0, maximumUnitPenalty, "preference_penalty_" + u);
            model.addAllowedAssignments(new IntVar[]{slotVar, facultyVar, scheduledVar, penaltyVar})
                    .addTuples(weightedChoices.toArray(long[][]::new));
            preferencePenaltyVars.add(penaltyVar);
            facultyVars.put(u, facultyVar);

            IntVar roomVar = model.newIntVar(0, Math.max(0, rooms.size() - 1), "room_" + u);
            List<long[]> roomSlotChoices = new ArrayList<>();
            for (int r = 0; r < rooms.size(); r++) {
                Room room = rooms.get(r);
                if (!isRoomSuitableForSubject(
                        room, unit.subject(), unit.section().getStudentCount(), unit.duration())) {
                    continue;
                }
                for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {
                    if (unit.duration() > 1 && !hasContiguousPeriods(slots, slots.get(slotIndex), unit.duration())) {
                        continue;
                    }
                    if (roomAvailableForLesson(
                            room, slots.get(slotIndex), unit.duration(), slots, activeBlackouts)) {
                        if (hasExternalResourceConflict(
                                fixedCommitments, null, room.getId(), slots.get(slotIndex), unit.duration())) {
                            continue;
                        }
                        roomSlotChoices.add(new long[]{slotIndex, r, 1});
                    }
                }
            }
            roomSlotChoices.add(new long[]{0, 0, 0});
            model.addAllowedAssignments(new IntVar[]{slotVar, roomVar, scheduledVar})
                    .addTuples(roomSlotChoices.toArray(long[][]::new));
            roomVars.put(u, roomVar);
        }
        addRepeatedSubjectDayPenalties(
                model, units, placementChoices, slots, constraints.getSoftPreferenceWeight(), softPenalties);
        addSectionGapPenalties(
                model, sections, placementChoices, slots, constraints.getSoftPreferenceWeight(), softPenalties);
        LinearExprBuilder objective = LinearExpr.newBuilder();
        long totalSoftPenalty = softPenalties.stream().mapToLong(SoftPenalty::weight).sum();
        long unassignedPenalty = maximumPreferencePenalty + totalSoftPenalty + 1;
        for (IntVar penalty : preferencePenaltyVars) {
            objective.addTerm(penalty, 1);
        }
        for (SoftPenalty penalty : softPenalties) {
            objective.addTerm(penalty.variable(), penalty.weight());
        }
        for (BoolVar unassigned : unassignedVars) {
            objective.addTerm(unassigned, unassignedPenalty);
        }
        model.minimize(objective);
        addMaximumConsecutiveTeachingConstraint(model, placementChoices, slots, allFaculty,
                constraints.getMaxConsecutiveTeachingHours(), fixedCommitments);
        addFacultyWeeklyWorkloadConstraint(model, placementChoices, allFaculty, fixedCommitments, slots);

        // Prevent each section, faculty, and room from overlapping by time.
        for (int u = 0; u < units.size(); u++) {
            LessonUnit unit = units.get(u);
            IntVar slotVar = slotVars.get(u);
            IntVar roomVar = roomVars.get(u);
            IntVar facultyVar = facultyVars.get(u);
            BoolVar scheduledVar = scheduledVars.get(u);
            for (int v = u + 1; v < units.size(); v++) {
                LessonUnit other = units.get(v);
                IntVar otherSlotVar = slotVars.get(v);
                BoolVar otherScheduledVar = scheduledVars.get(v);
                List<long[]> overlappingSlots = new ArrayList<>();
                List<long[]> shortTravelSlots = new ArrayList<>();
                for (int s1 = 0; s1 < slots.size(); s1++) {
                    for (int s2 = 0; s2 < slots.size(); s2++) {
                        if (overlaps(slots, s1, unit.duration(), s2, other.duration())) {
                            overlappingSlots.add(new long[]{s1, s2});
                        } else if (requiresTravelGap(slots, s1, unit.duration(), s2, other.duration(),
                                constraints.getMinimumTravelMinutes())) {
                            shortTravelSlots.add(new long[]{s1, s2});
                        }
                    }
                }

                if (!overlappingSlots.isEmpty()
                        && unit.section().getId().equals(other.section().getId())) {
                    List<long[]> overlappingSectionSlots = overlappingSlots.stream()
                            .map(pair -> new long[]{pair[0], pair[1], 1, 1})
                            .toList();
                    model.addForbiddenAssignments(new IntVar[]{
                                    slotVar, otherSlotVar, scheduledVar, otherScheduledVar})
                            .addTuples(overlappingSectionSlots.toArray(long[][]::new));
                }

                List<long[]> overlappingFacultySlots = new ArrayList<>();
                List<long[]> overlappingRoomSlots = new ArrayList<>();
                for (long[] slotPair : overlappingSlots) {
                    for (int f = 0; f < allFaculty.size(); f++) {
                        overlappingFacultySlots.add(
                                new long[]{slotPair[0], slotPair[1], f, f, 1, 1});
                    }
                    for (int r = 0; r < rooms.size(); r++) {
                        overlappingRoomSlots.add(
                                new long[]{slotPair[0], slotPair[1], r, r, 1, 1});
                    }
                }
                if (!overlappingFacultySlots.isEmpty()) {
                    model.addForbiddenAssignments(new IntVar[]{
                                    slotVar, otherSlotVar, facultyVar, facultyVars.get(v),
                                    scheduledVar, otherScheduledVar})
                            .addTuples(overlappingFacultySlots.toArray(long[][]::new));
                    model.addForbiddenAssignments(new IntVar[]{
                                    slotVar, otherSlotVar, roomVar, roomVars.get(v),
                                    scheduledVar, otherScheduledVar})
                            .addTuples(overlappingRoomSlots.toArray(long[][]::new));
                }

                List<long[]> travelConflicts = new ArrayList<>();
                for (long[] slotPair : shortTravelSlots) {
                    for (int f = 0; f < allFaculty.size(); f++) {
                        for (int firstRoom = 0; firstRoom < rooms.size(); firstRoom++) {
                            for (int secondRoom = 0; secondRoom < rooms.size(); secondRoom++) {
                                String firstWing = rooms.get(firstRoom).getWing();
                                String secondWing = rooms.get(secondRoom).getWing();
                                if (firstWing != null && secondWing != null
                                        && !firstWing.isBlank() && !secondWing.isBlank()
                                        && !firstWing.equalsIgnoreCase(secondWing)) {
                                    travelConflicts.add(new long[]{
                                            slotPair[0], slotPair[1], f, f, firstRoom, secondRoom, 1, 1});
                                }
                            }
                        }
                    }
                }
                if (!travelConflicts.isEmpty()) {
                    model.addForbiddenAssignments(new IntVar[]{
                            slotVar, otherSlotVar, facultyVar, facultyVars.get(v), roomVar, roomVars.get(v),
                            scheduledVar, otherScheduledVar})
                            .addTuples(travelConflicts.toArray(long[][]::new));
                }
            }
        }

        CpSolver solver = new CpSolver();
        solver.getParameters().setMaxTimeInSeconds(30);
        CpSolverStatus status = solver.solve(model);
        if (status != CpSolverStatus.OPTIMAL && status != CpSolverStatus.FEASIBLE) {
            throw new IllegalArgumentException("The timetable is infeasible: not enough compatible slots, faculty, or rooms.");
        }
        int scheduledCount = (int) units.stream()
                .filter(unit -> solver.value(scheduledVars.get(unit.unitIndex())) == 1)
                .count();
        if (draft == null && scheduledCount != units.size()) {
            throw new IllegalArgumentException("The timetable is infeasible: not enough compatible slots, faculty, or rooms.");
        }

        Timetable timetable = null;
        if (draft == null) {
            timetable = new Timetable();
            timetable.setAcademicYear(request.getAcademicYear());
            timetable.setSemester("Semester " + semester.getSemesterNumber());
            timetable.setAcademicTerm(semester);
            timetable.setName("Generated schedule");
            timetable.setDescription("Generated by the timetable optimization service.");
            timetable.setSections(new LinkedHashSet<>(sections));
            timetableVersioningService.preparePublication(timetable);
            timetable = timetableRepository.save(timetable);
        }

        List<TimetableEntry> entries = new ArrayList<>();
        List<DraftAssignment> draftAssignments = new ArrayList<>();
        for (LessonUnit unit : units) {
            int u = unit.unitIndex();
            if (solver.value(scheduledVars.get(u)) == 0) continue;
            int slotIndex = (int) solver.value(slotVars.get(u));
            int roomIndex = (int) solver.value(roomVars.get(u));
            int facultyIndex = (int) solver.value(facultyVars.get(u));

            Faculty faculty = allFaculty.get(facultyIndex);
            Room room = rooms.get(roomIndex);
            if (draft != null) {
                DraftAssignment assignment = new DraftAssignment();
                assignment.setDraft(draft);
                assignment.setRequirement(unit.requirement());
                assignment.setUnitIndex(unit.requirementUnitIndex());
                assignment.setFaculty(faculty);
                assignment.setRoom(room);
                assignment.setTimeSlot(slots.get(slotIndex));
                assignment.setDurationPeriods(unit.duration());
                assignment.setLocked(false);
                assignment.setPlacementSource("OPTIMIZER");
                draftAssignments.add(assignment);
            } else {
                TimetableEntry entry = new TimetableEntry();
                entry.setTimetable(timetable);
                entry.setSection(unit.section());
                entry.setSubject(unit.subject());
                entry.setFaculty(faculty);
                entry.setRoom(room);
                entry.setTimeSlot(slots.get(slotIndex));
                entry.setDurationPeriods(unit.duration());
                entry.setSessionType(unit.subject().getSubjectType());
                entry.setAssignmentSource(AssignmentSource.SCHEDULER);
                entries.add(entry);
            }
        }
        if (draft != null) {
            draftAssignments = new ArrayList<>(draftAssignmentRepository.saveAll(draftAssignments));
            return new SolverResult(null, new DraftSolveResult(
                    draftAssignments,
                    status.name(),
                    solver.numBranches(),
                    solver.numConflicts(),
                    solver.objectiveValue(),
                    solver.wallTime(),
                    units.size(),
                    null));
        }
        entries = timetableEntryRepository.saveAll(entries);

        List<TimeSlot> responseSlots = slots;
        List<TimetableEntryResponse> responses = entries.stream()
                .map(entry -> TimetableEntryMapper.toResponse(entry, responseSlots))
                .toList();
        return new SolverResult(new GenerateTimetableResponse(
                timetable.getId(), status.name(), "Scheduled " + entries.size() + " sessions", responses), null);
    }

    private static boolean overlaps(List<TimeSlot> slots, int firstStart, int firstDuration,
                                    int secondStart, int secondDuration) {
        TimeSlot first = slots.get(firstStart);
        TimeSlot second = slots.get(secondStart);
        if (!first.getDayOfWeek().equals(second.getDayOfWeek())) return false;
        int firstEnd = first.getPeriodNumber() + Math.max(0, firstDuration - 1);
        int secondEnd = second.getPeriodNumber() + Math.max(0, secondDuration - 1);
        return first.getPeriodNumber() <= secondEnd && second.getPeriodNumber() <= firstEnd;
    }

    static boolean hasContiguousPeriods(List<TimeSlot> slots, TimeSlot start, int duration) {
        for (int offset = 1; offset < duration; offset++) {
            int currentPeriod = start.getPeriodNumber() + offset;
            boolean present = slots.stream().anyMatch(slot ->
                    slot.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                            && slot.getPeriodNumber() == currentPeriod);
            if (!present) return false;
        }
        return true;
    }

    static boolean isRoomSuitableForSubject(Room room, Subject subject, Integer studentCount, int duration) {
        if (studentCount == null || studentCount < 1
                || room.getCapacity() == null || room.getCapacity() < studentCount) {
            return false;
        }
        boolean labRequired = duration > 1 || subject.getSubjectType() == SubjectType.PRACTICAL_LAB;
        if (labRequired != Boolean.TRUE.equals(room.getLab())) {
            return false;
        }
        List<RoomEquipment> equipment = room.getEquipment();
        return subject.getRequiredEquipment().stream().allMatch(required ->
                equipment != null && equipment.stream()
                        .filter(item -> item.getStatus() == EquipmentStatus.ONLINE)
                        .anyMatch(item -> containsIgnoreCase(item.getName(), required)
                                || containsIgnoreCase(item.getEquipmentType(), required)));
    }

    private static boolean containsIgnoreCase(String value, String required) {
        return value != null && required != null
                && value.toLowerCase(Locale.ROOT).contains(required.toLowerCase(Locale.ROOT));
    }

    static boolean hasExternalResourceConflict(
            List<TimetableEntry> commitments,
            Long facultyId,
            Long roomId,
            TimeSlot start,
            int duration) {
        int startPeriod = start.getPeriodNumber();
        int endPeriod = startPeriod + duration;
        return commitments.stream()
                .filter(entry -> facultyId != null && facultyId.equals(entry.getFaculty().getId())
                        || roomId != null && roomId.equals(entry.getRoom().getId()))
                .anyMatch(entry -> entry.getTimeSlot().getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                        && startPeriod < entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods()
                        && entry.getTimeSlot().getPeriodNumber() < endPeriod);
    }

    private static long sessionMinutes(TimeSlot start, int duration, List<TimeSlot> slots) {
        LocalTime[] range = lessonRange(slots, start, duration);
        return range == null ? duration * 60L : Duration.between(range[0], range[1]).toMinutes();
    }

    private static long sessionMinutes(TimetableEntry entry, List<TimeSlot> slots) {
        return sessionMinutes(entry.getTimeSlot(), entry.getDurationPeriods(), slots);
    }

    static boolean isFacultyAvailable(TimeSlot start, int duration,
                                      List<TimeSlot> slots,
                                      List<FacultyAvailability> availability) {
        if (availability.isEmpty()) return true;
        List<TimeSlot> lessonSlots = new ArrayList<>();
        for (int period = 0; period < duration; period++) {
            int currentPeriod = start.getPeriodNumber() + period;
            TimeSlot lessonSlot = slots.stream()
                    .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                            && slot.getPeriodNumber() == currentPeriod)
                    .findFirst().orElse(null);
            if (lessonSlot == null) return false;
            lessonSlots.add(lessonSlot);
        }
        LocalTime lessonStart = parseTime(lessonSlots.get(0).getStartTime());
        LocalTime lessonEnd = parseTime(lessonSlots.get(lessonSlots.size() - 1).getEndTime());
        String day = start.getDayOfWeek().toUpperCase(Locale.ROOT);

        List<FacultyAvailability> windows = availability.stream()
                .filter(item -> item.getDayOfWeek().equals(day))
                .toList();
        boolean hasAllowedWindows = availability.stream()
                .anyMatch(item -> item.getAvailabilityType() == FacultyAvailabilityType.AVAILABLE);
        if (hasAllowedWindows && windows.stream()
                .filter(item -> item.getAvailabilityType() == FacultyAvailabilityType.AVAILABLE)
                .noneMatch(item -> !lessonStart.isBefore(item.getStartTime())
                        && !lessonEnd.isAfter(item.getEndTime()))) {
            return false;
        }
        return windows.stream()
                .filter(TimetableSolverService::isHardAvailability)
                .noneMatch(item -> lessonStart.isBefore(item.getEndTime())
                        && item.getStartTime().isBefore(lessonEnd));
    }

    private static boolean isHardAvailability(FacultyAvailability item) {
        if (item.getAvailabilityType() == FacultyAvailabilityType.UNAVAILABLE) return true;
        return item.getAvailabilityType() != FacultyAvailabilityType.PREFERRED
                && item.getAvailabilityType() != FacultyAvailabilityType.AVAILABLE
                && item.isHardConstraint();
    }

    static boolean isConfiguredWorkingSlot(TimeSlot slot, SchedulingConstraintConfig config) {
        LocalTime start = parseTime(slot.getStartTime());
        LocalTime end = parseTime(slot.getEndTime());
        DayOfWeek day;
        try {
            day = DayOfWeek.valueOf(slot.getDayOfWeek().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return false;
        }
        if (!config.getWorkingDays().contains(day)
                || start.isBefore(config.getWorkingStart())
                || end.isAfter(config.getWorkingEnd())) {
            return false;
        }
        if (config.isMandatoryBreakEnabled() && config.isHardBreakConstraint()
                && overlaps(start, end, config.getBreakStart(), config.getBreakEnd())) {
            return false;
        }
        return day != DayOfWeek.FRIDAY || !config.isFridayBlackoutEnabled()
                || !config.isHardFridayConstraint() || !end.isAfter(config.getFridayLatestEnd());
    }

    static boolean isInstitutionalWindowAllowed(
            TimeSlot start, int duration, List<TimeSlot> slots, SchedulingConstraintConfig config) {
        LocalTime[] range = lessonRange(slots, start, duration);
        if (range == null) return false;
        try {
            if (!config.getWorkingDays().contains(DayOfWeek.valueOf(start.getDayOfWeek().toUpperCase(Locale.ROOT)))) {
                return false;
            }
        } catch (IllegalArgumentException exception) {
            return false;
        }
        if (range[0].isBefore(config.getWorkingStart()) || range[1].isAfter(config.getWorkingEnd())) return false;
        if (config.isMandatoryBreakEnabled() && config.isHardBreakConstraint()
                && overlaps(range[0], range[1], config.getBreakStart(), config.getBreakEnd())) return false;
        return !"FRIDAY".equalsIgnoreCase(start.getDayOfWeek())
                || !config.isFridayBlackoutEnabled() || !config.isHardFridayConstraint()
                || !range[1].isAfter(config.getFridayLatestEnd());
    }

    private static int getSoftConstraintPenalty(
            TimeSlot start, int duration, List<TimeSlot> slots,
            List<FacultyAvailability> availability, SchedulingConstraintConfig config) {
        LocalTime[] range = lessonRange(slots, start, duration);
        if (range == null) return 100000;
        int penalty = 0;
        List<FacultyAvailability> preferredToday = availability.stream()
                .filter(item -> item.getAvailabilityType() == FacultyAvailabilityType.PREFERRED
                        && item.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek()))
                .toList();
        if (!preferredToday.isEmpty() && preferredToday.stream().noneMatch(item ->
                !range[0].isBefore(item.getStartTime()) && !range[1].isAfter(item.getEndTime()))) {
            int priority = preferredToday.stream().mapToInt(FacultyAvailability::getConstraintPriority).max().orElse(1);
            penalty += config.getSoftPreferenceWeight() * priority;
        }
        if (config.isMandatoryBreakEnabled() && !config.isHardBreakConstraint()
                && overlaps(range[0], range[1], config.getBreakStart(), config.getBreakEnd())) {
            penalty += config.getSoftPreferenceWeight();
        }
        if ("FRIDAY".equalsIgnoreCase(start.getDayOfWeek())
                && config.isFridayBlackoutEnabled() && !config.isHardFridayConstraint()
                && range[1].isAfter(config.getFridayLatestEnd())) {
            penalty += config.getSoftPreferenceWeight();
        }
        return penalty;
    }

    private boolean roomAvailableForLesson(
            Room room, TimeSlot start, int duration, List<TimeSlot> slots, List<FacilityBlackout> blackouts) {
        for (int period = 0; period < duration; period++) {
            int currentPeriod = start.getPeriodNumber() + period;
            TimeSlot occupiedSlot = slots.stream()
                    .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                            && slot.getPeriodNumber() == currentPeriod)
                    .findFirst().orElse(null);
            if (occupiedSlot == null || facilityBlackoutService.isBlocked(blackouts, room.getId(), occupiedSlot)) {
                return false;
            }
        }
        return true;
    }

    private static void addMaximumConsecutiveTeachingConstraint(
            CpModel model, List<PlacementChoice> placements, List<TimeSlot> slots,
            List<Faculty> faculties, int maximumHours, List<TimetableEntry> fixedCommitments) {
        if (maximumHours < 1) return;
        Map<String, Set<Integer>> periodsByDay = new HashMap<>();
        for (TimeSlot slot : slots) {
            periodsByDay.computeIfAbsent(slot.getDayOfWeek().toUpperCase(Locale.ROOT), key -> new HashSet<>())
                    .add(slot.getPeriodNumber());
        }
        for (Map.Entry<String, Set<Integer>> dayEntry : periodsByDay.entrySet()) {
            Set<Integer> periods = dayEntry.getValue();
            for (int firstPeriod : periods) {
                boolean consecutive = true;
                for (int offset = 0; offset <= maximumHours; offset++) {
                    if (!periods.contains(firstPeriod + offset)) {
                        consecutive = false;
                        break;
                    }
                }
                if (!consecutive) continue;
                for (int faculty = 0; faculty < faculties.size(); faculty++) {
                    int facultyIndex = faculty;
                    Long facultyId = faculties.get(facultyIndex).getId();
                    List<IntVar> busy = new ArrayList<>();
                    Set<Integer> fixedPeriods = fixedCommitments.stream()
                            .filter(entry -> entry.getFaculty().getId().equals(facultyId))
                            .filter(entry -> entry.getTimeSlot().getDayOfWeek()
                                    .equalsIgnoreCase(dayEntry.getKey()))
                            .flatMap(entry -> java.util.stream.IntStream.range(
                                    entry.getTimeSlot().getPeriodNumber(),
                                    entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods()).boxed())
                            .collect(java.util.stream.Collectors.toSet());
                    for (int offset = 0; offset <= maximumHours; offset++) {
                        int period = firstPeriod + offset;
                        if (fixedPeriods.contains(period)) {
                            continue;
                        }
                        List<IntVar> choices = placements.stream()
                                .filter(choice -> choice.facultyIndex() == facultyIndex
                                        && slots.get(choice.slotIndex()).getDayOfWeek().equalsIgnoreCase(dayEntry.getKey())
                                        && slots.get(choice.slotIndex()).getPeriodNumber() <= period
                                        && slots.get(choice.slotIndex()).getPeriodNumber() + choice.duration() > period)
                                .map(PlacementChoice::active)
                                .map(value -> (IntVar) value)
                                .toList();
                        if (!choices.isEmpty()) {
                            BoolVar occupied = model.newBoolVar("busy_" + facultyIndex + "_" + dayEntry.getKey() + "_" + period);
                            model.addMaxEquality(occupied, choices.toArray(IntVar[]::new));
                            busy.add(occupied);
                        }
                    }
                    if (!busy.isEmpty()) {
                        long fixedBusyPeriods = java.util.stream.IntStream.rangeClosed(
                                        firstPeriod, firstPeriod + maximumHours)
                                .filter(fixedPeriods::contains)
                                .count();
                        model.addLessOrEqual(
                                LinearExpr.sum(busy.toArray(IntVar[]::new)),
                                Math.max(0, maximumHours - fixedBusyPeriods));
                    }
                }
            }
        }
    }

    private static void addFacultyWeeklyWorkloadConstraint(
            CpModel model,
            List<PlacementChoice> placements,
            List<Faculty> faculties,
            List<TimetableEntry> fixedCommitments,
            List<TimeSlot> slots) {
        Map<Long, Long> committedMinutes = new HashMap<>();
        for (TimetableEntry entry : fixedCommitments) {
            committedMinutes.merge(
                    entry.getFaculty().getId(), sessionMinutes(entry, slots), Long::sum);
        }
        for (int facultyIndex = 0; facultyIndex < faculties.size(); facultyIndex++) {
            Faculty faculty = faculties.get(facultyIndex);
            Integer maximumWeeklyHours = faculty.getMaxWeeklyHours();
            long maximumMinutes = Math.max(0, maximumWeeklyHours == null ? 16 : maximumWeeklyHours) * 60L;
            long remainingMinutes = Math.max(
                    0, maximumMinutes - committedMinutes.getOrDefault(faculty.getId(), 0L));
            LinearExprBuilder weeklyLoad = LinearExpr.newBuilder();
            boolean hasPlacement = false;
            for (PlacementChoice placement : placements) {
                if (placement.facultyIndex() == facultyIndex) {
                    weeklyLoad.addTerm(placement.active(), placement.workloadMinutes());
                    hasPlacement = true;
                }
            }
            if (hasPlacement) {
                model.addLessOrEqual(weeklyLoad, remainingMinutes);
            }
        }
    }

    private static void addRepeatedSubjectDayPenalties(
            CpModel model,
            List<LessonUnit> units,
            List<PlacementChoice> placements,
            List<TimeSlot> slots,
            int weight,
            List<SoftPenalty> penalties) {
        if (weight <= 0) return;
        List<String> days = slots.stream()
                .map(slot -> slot.getDayOfWeek().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        Map<Integer, Map<String, BoolVar>> scheduledByDay = new HashMap<>();
        for (LessonUnit unit : units) {
            Map<String, BoolVar> unitDays = new HashMap<>();
            for (String day : days) {
                List<IntVar> choices = placements.stream()
                        .filter(choice -> choice.unitIndex() == unit.unitIndex())
                        .filter(choice -> slots.get(choice.slotIndex()).getDayOfWeek()
                                .equalsIgnoreCase(day))
                        .map(PlacementChoice::active)
                        .map(choice -> (IntVar) choice)
                        .toList();
                if (!choices.isEmpty()) {
                    BoolVar scheduledOnDay = model.newBoolVar(
                            "unit_" + unit.unitIndex() + "_on_" + day);
                    model.addMaxEquality(scheduledOnDay, choices.toArray(IntVar[]::new));
                    unitDays.put(day, scheduledOnDay);
                }
            }
            scheduledByDay.put(unit.unitIndex(), unitDays);
        }
        for (int first = 0; first < units.size(); first++) {
            for (int second = first + 1; second < units.size(); second++) {
                LessonUnit firstUnit = units.get(first);
                LessonUnit secondUnit = units.get(second);
                if (!firstUnit.requirement().getId().equals(secondUnit.requirement().getId())) continue;
                for (String day : days) {
                    BoolVar firstOnDay = scheduledByDay.get(firstUnit.unitIndex()).get(day);
                    BoolVar secondOnDay = scheduledByDay.get(secondUnit.unitIndex()).get(day);
                    if (firstOnDay == null || secondOnDay == null) continue;
                    BoolVar repeated = model.newBoolVar(
                            "same_subject_day_" + firstUnit.unitIndex() + "_" + secondUnit.unitIndex() + "_" + day);
                    model.addBoolAnd(new Literal[]{firstOnDay, secondOnDay}).onlyEnforceIf(repeated);
                    model.addBoolOr(new Literal[]{firstOnDay.not(), secondOnDay.not(), repeated});
                    penalties.add(new SoftPenalty(repeated, weight));
                }
            }
        }
    }

    private static void addSectionGapPenalties(
            CpModel model,
            List<Section> sections,
            List<PlacementChoice> placements,
            List<TimeSlot> slots,
            int weight,
            List<SoftPenalty> penalties) {
        if (weight <= 0) return;
        Map<String, Set<Integer>> periodsByDay = new HashMap<>();
        for (TimeSlot slot : slots) {
            periodsByDay.computeIfAbsent(slot.getDayOfWeek().toUpperCase(Locale.ROOT), key -> new HashSet<>())
                    .add(slot.getPeriodNumber());
        }
        for (Section section : sections) {
            for (Map.Entry<String, Set<Integer>> dayEntry : periodsByDay.entrySet()) {
                List<Integer> periods = dayEntry.getValue().stream().sorted().toList();
                Map<Integer, BoolVar> occupiedByPeriod = new HashMap<>();
                for (int period : periods) {
                    List<IntVar> choices = placements.stream()
                            .filter(choice -> choice.sectionId().equals(section.getId()))
                            .filter(choice -> {
                                TimeSlot start = slots.get(choice.slotIndex());
                                return start.getDayOfWeek().equalsIgnoreCase(dayEntry.getKey())
                                        && start.getPeriodNumber() <= period
                                        && start.getPeriodNumber() + choice.duration() > period;
                            })
                            .map(PlacementChoice::active)
                            .map(choice -> (IntVar) choice)
                            .toList();
                    BoolVar occupied = model.newBoolVar(
                            "section_" + section.getId() + "_" + dayEntry.getKey() + "_period_" + period);
                    if (choices.isEmpty()) {
                        model.addEquality(occupied, 0);
                    } else {
                        model.addMaxEquality(occupied, choices.toArray(IntVar[]::new));
                    }
                    occupiedByPeriod.put(period, occupied);
                }
                for (int index = 1; index < periods.size() - 1; index++) {
                    int previousPeriod = periods.get(index - 1);
                    int currentPeriod = periods.get(index);
                    int nextPeriod = periods.get(index + 1);
                    if (currentPeriod != previousPeriod + 1 || nextPeriod != currentPeriod + 1) continue;
                    BoolVar gap = model.newBoolVar(
                            "section_gap_" + section.getId() + "_" + dayEntry.getKey() + "_" + currentPeriod);
                    BoolVar previous = occupiedByPeriod.get(previousPeriod);
                    BoolVar current = occupiedByPeriod.get(currentPeriod);
                    BoolVar next = occupiedByPeriod.get(nextPeriod);
                    model.addLessOrEqual(gap, previous);
                    model.addLessOrEqual(gap, next);
                    model.addLessOrEqual(LinearExpr.sum(new IntVar[]{gap, current}), 1);
                    model.addGreaterOrEqual(
                            LinearExpr.newBuilder()
                                    .add(gap)
                                    .add(current)
                                    .addTerm(previous, -1)
                                    .addTerm(next, -1),
                            -1);
                    penalties.add(new SoftPenalty(gap, weight));
                }
            }
        }
    }

    private static boolean requiresTravelGap(
            List<TimeSlot> slots, int firstStart, int firstDuration, int secondStart, int secondDuration, int minimumMinutes) {
        if (minimumMinutes <= 0) return false;
        TimeSlot first = slots.get(firstStart);
        TimeSlot second = slots.get(secondStart);
        if (!first.getDayOfWeek().equalsIgnoreCase(second.getDayOfWeek())) return false;
        LocalTime[] firstRange = lessonRange(slots, first, firstDuration);
        LocalTime[] secondRange = lessonRange(slots, second, secondDuration);
        if (firstRange == null || secondRange == null) return false;
        LocalTime earlierEnd;
        LocalTime laterStart;
        if (!firstRange[1].isAfter(secondRange[0])) {
            earlierEnd = firstRange[1];
            laterStart = secondRange[0];
        } else if (!secondRange[1].isAfter(firstRange[0])) {
            earlierEnd = secondRange[1];
            laterStart = firstRange[0];
        } else {
            return false;
        }
        long gap = Duration.between(earlierEnd, laterStart).toMinutes();
        return gap >= 0 && gap < minimumMinutes;
    }

    private static LocalTime[] lessonRange(List<TimeSlot> slots, TimeSlot start, int duration) {
        TimeSlot last = slots.stream()
                .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(start.getDayOfWeek())
                        && slot.getPeriodNumber() == start.getPeriodNumber() + duration - 1)
                .findFirst().orElse(null);
        if (last == null) return null;
        return new LocalTime[]{parseTime(start.getStartTime()), parseTime(last.getEndTime())};
    }

    private static boolean overlaps(LocalTime firstStart, LocalTime firstEnd, LocalTime secondStart, LocalTime secondEnd) {
        return firstStart.isBefore(secondEnd) && secondStart.isBefore(firstEnd);
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException exception) {
            return LocalTime.parse(value, DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        }
    }
}
