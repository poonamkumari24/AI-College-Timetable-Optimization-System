package com.timetable_api.service;

import com.timetable_api.dto.request.AvailabilitySubmissionActionRequest;
import com.timetable_api.dto.request.FacultyAvailabilityDraftRequest;
import com.timetable_api.dto.response.AvailabilityConflictResponse;
import com.timetable_api.dto.response.AvailabilitySubmissionResponse;
import com.timetable_api.dto.response.AvailabilitySummaryResponse;
import com.timetable_api.dto.response.FacilityBlackoutResponse;
import com.timetable_api.dto.response.FacultyAvailabilityResponse;
import com.timetable_api.dto.response.FacultyAvailabilityWeeklyResponse;
import com.timetable_api.dto.response.SchedulingConstraintResponse;
import com.timetable_api.dto.response.TimeSlotResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.entity.AvailabilitySubmission;
import com.timetable_api.entity.AvailabilitySubmissionStatus;
import com.timetable_api.entity.Faculty;
import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyAvailabilityType;
import com.timetable_api.entity.FacultyStatus;
import com.timetable_api.entity.FacilityBlackout;
import com.timetable_api.entity.SchedulingConstraintConfig;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.mapper.TimetableEntryMapper;
import com.timetable_api.repository.AvailabilitySubmissionRepository;
import com.timetable_api.repository.FacultyAvailabilityRepository;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityWorkflowService {
    private final FacultyAvailabilityService availabilityService;
    private final AvailabilitySubmissionRepository submissionRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final FacultyRepository facultyRepository;
    private final SemesterRepository semesterRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final FacilityBlackoutService blackoutService;
    private final SchedulingConstraintService constraintService;

    public AvailabilityWorkflowService(
            FacultyAvailabilityService availabilityService,
            AvailabilitySubmissionRepository submissionRepository,
            FacultyAvailabilityRepository availabilityRepository,
            FacultyRepository facultyRepository,
            SemesterRepository semesterRepository,
            TimeSlotRepository timeSlotRepository,
            TimetableRepository timetableRepository,
            TimetableEntryRepository timetableEntryRepository,
            FacilityBlackoutService blackoutService,
            SchedulingConstraintService constraintService) {
        this.availabilityService = availabilityService;
        this.submissionRepository = submissionRepository;
        this.availabilityRepository = availabilityRepository;
        this.facultyRepository = facultyRepository;
        this.semesterRepository = semesterRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.timetableRepository = timetableRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.blackoutService = blackoutService;
        this.constraintService = constraintService;
    }

    @Transactional
    public List<FacultyAvailabilityResponse> saveDraft(Long facultyId, FacultyAvailabilityDraftRequest draft) {
        return availabilityService.saveDraft(facultyId, draft).stream()
                .map(AvailabilityWorkflowService::toAvailabilityResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FacultyAvailabilityWeeklyResponse getWeekly(Long facultyId, Long semesterId) {
        Faculty faculty = requireFaculty(facultyId);
        Timetable timetable = getTimetable(semesterId);
        List<TimetableEntry> assignments = timetable == null ? List.of()
                : timetableEntryRepository.findByTimetableIdAndFacultyId(timetable.getId(), facultyId);
        List<TimeSlot> timeSlots = timeSlotRepository.findAll().stream()
                .sorted(Comparator.comparing(TimeSlot::getDayOfWeek)
                        .thenComparing(TimeSlot::getStartTime))
                .toList();
        return new FacultyAvailabilityWeeklyResponse(
                faculty.getId(),
                semesterId,
                availabilityService.getByFaculty(facultyId, semesterId).stream()
                        .map(AvailabilityWorkflowService::toAvailabilityResponse).toList(),
                assignments.stream()
                        .map(entry -> TimetableEntryMapper.toResponse(entry, timeSlots))
                        .toList(),
                timeSlots.stream().map(AvailabilityWorkflowService::toTimeSlotResponse).toList(),
                constraintService.getResponse(),
                getFacultyConflicts(faculty, semesterId, assignments));
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySubmissionResponse> getRoster(
            Long semesterId, Long departmentId, String search) {
        validateSemester(semesterId);
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return facultyRepository.findAll().stream()
                .filter(faculty -> faculty.getStatus() == FacultyStatus.ACTIVE)
                .filter(faculty -> departmentId == null
                        || faculty.getDepartment().getId().equals(departmentId))
                .filter(faculty -> query.isEmpty()
                        || faculty.getName().toLowerCase(Locale.ROOT).contains(query)
                        || faculty.getEmployeeCode().toLowerCase(Locale.ROOT).contains(query)
                        || faculty.getDepartment().getName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(Faculty::getName, String.CASE_INSENSITIVE_ORDER))
                .map(faculty -> toSubmissionResponse(faculty, getSubmission(faculty.getId(), semesterId), semesterId))
                .toList();
    }

    @Transactional(readOnly = true)
    public AvailabilitySubmissionResponse getSubmissionStatus(Long facultyId, Long semesterId) {
        Faculty faculty = requireFaculty(facultyId);
        validateSemester(semesterId);
        return toSubmissionResponse(faculty, getSubmission(facultyId, semesterId), semesterId);
    }

    @Transactional
    public AvailabilitySubmissionResponse submit(
            Long facultyId, AvailabilitySubmissionActionRequest request) {
        Faculty faculty = requireFaculty(facultyId);
        validateSemester(request.semesterId());
        List<AvailabilityConflictResponse> conflicts =
                getFacultyConflicts(faculty, request.semesterId(), getAssignments(facultyId, request.semesterId()));
        if (!conflicts.isEmpty()) {
            throw new IllegalArgumentException("Availability was not submitted: "
                    + conflicts.stream().map(AvailabilityConflictResponse::explanation)
                    .distinct().reduce((first, second) -> first + " " + second).orElse("Resolve the listed conflicts."));
        }
        AvailabilitySubmission submission = getOrCreateSubmission(faculty, request.semesterId());
        submission.setStatus(AvailabilitySubmissionStatus.SUBMITTED);
        submission.setSubmittedAt(LocalDateTime.now());
        submission.setVerifiedAt(null);
        submission.setRemarks(request.remarks());
        return toSubmissionResponse(faculty, submissionRepository.save(submission), request.semesterId());
    }

    @Transactional
    public AvailabilitySubmissionResponse verify(
            Long facultyId, AvailabilitySubmissionActionRequest request) {
        Faculty faculty = requireFaculty(facultyId);
        AvailabilitySubmission submission = getOrCreateSubmission(faculty, request.semesterId());
        if (submission.getStatus() != AvailabilitySubmissionStatus.SUBMITTED) {
            throw new IllegalArgumentException("Only a submitted availability record can be verified.");
        }
        submission.setStatus(AvailabilitySubmissionStatus.VERIFIED);
        submission.setVerifiedAt(LocalDateTime.now());
        submission.setRemarks(request.remarks());
        return toSubmissionResponse(faculty, submissionRepository.save(submission), request.semesterId());
    }

    @Transactional
    public AvailabilitySubmissionResponse exempt(
            Long facultyId, AvailabilitySubmissionActionRequest request) {
        Faculty faculty = requireFaculty(facultyId);
        AvailabilitySubmission submission = getOrCreateSubmission(faculty, request.semesterId());
        submission.setStatus(AvailabilitySubmissionStatus.EXEMPT);
        submission.setSubmittedAt(null);
        submission.setVerifiedAt(null);
        submission.setRemarks(request.remarks());
        return toSubmissionResponse(faculty, submissionRepository.save(submission), request.semesterId());
    }

    @Transactional(readOnly = true)
    public AvailabilitySummaryResponse getSummary(Long semesterId) {
        validateSemester(semesterId);
        List<Faculty> activeFaculty = facultyRepository.findAll().stream()
                .filter(faculty -> faculty.getStatus() == FacultyStatus.ACTIVE).toList();
        List<AvailabilitySubmission> submissions = findSubmissions(semesterId);
        long submitted = submissions.stream()
                .filter(item -> item.getStatus() == AvailabilitySubmissionStatus.SUBMITTED
                        || item.getStatus() == AvailabilitySubmissionStatus.VERIFIED).count();
        long pendingVerification = submissions.stream()
                .filter(item -> item.getStatus() == AvailabilitySubmissionStatus.SUBMITTED).count();
        long protectedSlots = availabilityRepository.findAll().stream()
                .filter(item -> isTermApplicable(item.getSemester(), semesterId))
                .filter(item -> item.getAvailabilityType() == FacultyAvailabilityType.PROTECTED_RESEARCH
                        || item.getAvailabilityType() == FacultyAvailabilityType.DEPARTMENT_MEETING)
                .count();
        long activeBlackouts = blackoutService.getAll(null, semesterId, null, null, null).stream()
                .filter(FacilityBlackout::isActive)
                .count();
        Timetable timetable = getTimetable(semesterId);
        Double satisfaction = timetable == null ? null : calculatePreferenceSatisfaction(timetable, semesterId);
        return new AvailabilitySummaryResponse(
                submitted,
                activeFaculty.size(),
                pendingVerification,
                protectedSlots,
                activeBlackouts,
                satisfaction,
                satisfaction != null);
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long semesterId, Long departmentId, String search, boolean facilityMode) {
        StringBuilder csv = new StringBuilder();
        if (facilityMode) {
            csv.append("Facility ID,Facility,Building,Term,Type,Start Date,End Date,Day,Start Time,End Time,Recurring,Active,Reason\r\n");
            for (FacilityBlackout blackout : blackoutService.getAll(null, semesterId, null, null, null)) {
                RoomCsv.append(csv,
                        blackout.getRoom().getId(), blackout.getRoom().getName(), blackout.getRoom().getBuilding(),
                        termName(blackout.getSemester()), blackout.getBlackoutType(), blackout.getStartDate(),
                        blackout.getEndDate(), blackout.getDayOfWeek(), blackout.getStartTime(), blackout.getEndTime(),
                        blackout.isRecurringWeekly(), blackout.isActive(), blackout.getReason());
            }
            return csv.toString();
        }

        csv.append("Faculty ID,Faculty Name,Department,Term,Day,Start Time,End Time,Availability Type,Priority,Hard Constraint,Submission Status\r\n");
        for (AvailabilitySubmissionResponse rosterItem : getRoster(semesterId, departmentId, search)) {
            List<FacultyAvailability> entries = availabilityService.getByFaculty(rosterItem.facultyId(), semesterId);
            if (entries.isEmpty()) {
                RoomCsv.append(csv, rosterItem.employeeCode(), rosterItem.facultyName(), rosterItem.departmentName(),
                        semesterName(semesterId), "", "", "", "", "", "", "", rosterItem.status());
            } else {
                for (FacultyAvailability entry : entries) {
                    RoomCsv.append(csv, rosterItem.employeeCode(), rosterItem.facultyName(), rosterItem.departmentName(),
                            semesterName(semesterId), entry.getDayOfWeek(), entry.getStartTime(), entry.getEndTime(),
                            entry.getAvailabilityType(), entry.getConstraintPriority(), entry.isHardConstraint(),
                            rosterItem.status());
                }
            }
        }
        return csv.toString();
    }

    private List<AvailabilityConflictResponse> getFacultyConflicts(
            Faculty faculty, Long semesterId, List<TimetableEntry> assignments) {
        List<AvailabilityConflictResponse> conflicts = new ArrayList<>();
        List<FacultyAvailability> windows = availabilityService.getByFaculty(faculty.getId(), semesterId);
        SchedulingConstraintConfig config = constraintService.getCurrent();
        double scheduledHours = assignments.stream().mapToDouble(AvailabilityWorkflowService::entryHours).sum();
        if (faculty.getMaxWeeklyHours() != null && scheduledHours > faculty.getMaxWeeklyHours()) {
            conflicts.add(new AvailabilityConflictResponse("faculty", faculty.getId(), faculty.getName(),
                    null, null, null, "WORKLOAD", "Scheduled workload exceeds the faculty member's maximum weekly hours."));
        }
        for (TimetableEntry entry : assignments) {
            TimeSlot slot = entry.getTimeSlot();
            LocalTime start = parseTime(slot.getStartTime());
            LocalTime end = parseTime(slot.getEndTime());
            for (FacultyAvailability window : windows) {
                if (!window.getDayOfWeek().equalsIgnoreCase(slot.getDayOfWeek())
                        || !isHard(window)
                        || !overlaps(start, end, window.getStartTime(), window.getEndTime())) continue;
                conflicts.add(new AvailabilityConflictResponse(
                        "faculty", faculty.getId(), faculty.getName(), slot.getDayOfWeek(),
                        slot.getStartTime(), slot.getEndTime(), "HARD_AVAILABILITY",
                        "A saved class overlaps the faculty member's hard " + window.getAvailabilityType()
                                + " interval" + noteSuffix(window.getNote()) + "."));
            }
            if (config.isMandatoryBreakEnabled() && config.isHardBreakConstraint()
                    && overlaps(start, end, config.getBreakStart(), config.getBreakEnd())) {
                conflicts.add(new AvailabilityConflictResponse("faculty", faculty.getId(), faculty.getName(),
                        slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime(), "MANDATORY_BREAK",
                        "A saved class overlaps the configured mandatory break."));
            }
            if ("FRIDAY".equalsIgnoreCase(slot.getDayOfWeek())
                    && config.isFridayBlackoutEnabled() && config.isHardFridayConstraint()
                    && end.isAfter(config.getFridayLatestEnd())) {
                conflicts.add(new AvailabilityConflictResponse("faculty", faculty.getId(), faculty.getName(),
                        slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime(), "FRIDAY_CUTOFF",
                        "A saved class runs after Friday's configured scheduling cutoff."));
            }
        }
        addWorkloadSequenceConflicts(faculty, assignments, config, conflicts);
        addTravelConflicts(faculty, assignments, config, conflicts);
        return conflicts;
    }

    private void addWorkloadSequenceConflicts(
            Faculty faculty, List<TimetableEntry> assignments, SchedulingConstraintConfig config,
            List<AvailabilityConflictResponse> conflicts) {
        List<TimetableEntry> sorted = assignments.stream()
                .sorted(Comparator.comparing((TimetableEntry entry) -> entry.getTimeSlot().getDayOfWeek())
                        .thenComparing(entry -> entry.getTimeSlot().getPeriodNumber()))
                .toList();
        int current = 0;
        String currentDay = "";
        int previousPeriod = Integer.MIN_VALUE;
        for (TimetableEntry entry : sorted) {
            TimeSlot slot = entry.getTimeSlot();
            int period = slot.getPeriodNumber();
            if (!slot.getDayOfWeek().equalsIgnoreCase(currentDay) || period != previousPeriod + 1) current = 0;
            currentDay = slot.getDayOfWeek();
            current = Math.min(config.getMaxConsecutiveTeachingHours(), current) + 1;
            previousPeriod = period;
            if (current > config.getMaxConsecutiveTeachingHours()) {
                conflicts.add(new AvailabilityConflictResponse("faculty", faculty.getId(), faculty.getName(),
                        slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime(), "CONSECUTIVE_LOAD",
                        "The saved timetable exceeds the configured maximum consecutive teaching duration."));
            }
        }
    }

    private static void addTravelConflicts(
            Faculty faculty, List<TimetableEntry> assignments, SchedulingConstraintConfig config,
            List<AvailabilityConflictResponse> conflicts) {
        List<TimetableEntry> sorted = assignments.stream()
                .sorted(Comparator.comparing((TimetableEntry entry) -> entry.getTimeSlot().getDayOfWeek())
                        .thenComparing(entry -> entry.getTimeSlot().getStartTime()))
                .toList();
        for (int index = 1; index < sorted.size(); index++) {
            TimetableEntry previous = sorted.get(index - 1);
            TimetableEntry next = sorted.get(index);
            if (!next.getTimeSlot().getDayOfWeek().equalsIgnoreCase(previous.getTimeSlot().getDayOfWeek())
                    || previous.getRoom().getWing() == null || next.getRoom().getWing() == null
                    || previous.getRoom().getWing().equalsIgnoreCase(next.getRoom().getWing())) continue;
            long gap = Duration.between(parseTime(previous.getTimeSlot().getEndTime()),
                    parseTime(next.getTimeSlot().getStartTime())).toMinutes();
            if (gap >= 0 && gap < config.getMinimumTravelMinutes()) {
                conflicts.add(new AvailabilityConflictResponse("faculty", faculty.getId(), faculty.getName(),
                        next.getTimeSlot().getDayOfWeek(), previous.getTimeSlot().getEndTime(),
                        next.getTimeSlot().getStartTime(), "TRAVEL_GAP",
                        "The transition between facility wings is shorter than the configured travel interval."));
            }
        }
    }

    private Double calculatePreferenceSatisfaction(Timetable timetable, Long semesterId) {
        List<FacultyAvailability> preferences = availabilityRepository.findAll().stream()
                .filter(item -> item.getAvailabilityType() == FacultyAvailabilityType.PREFERRED
                        && isTermApplicable(item.getSemester(), semesterId))
                .toList();
        if (preferences.isEmpty()) return null;
        List<TimetableEntry> entries = timetableEntryRepository.findByTimetableId(timetable.getId());
        List<TimetableEntry> eligible = entries.stream().filter(entry -> preferences.stream()
                .anyMatch(preference -> preference.getFaculty().getId().equals(entry.getFaculty().getId())
                        && preference.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())))
                .toList();
        if (eligible.isEmpty()) return null;
        long satisfied = eligible.stream().filter(entry -> preferences.stream()
                .filter(preference -> preference.getFaculty().getId().equals(entry.getFaculty().getId())
                        && preference.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek()))
                .anyMatch(preference -> !parseTime(entry.getTimeSlot().getStartTime()).isBefore(preference.getStartTime())
                        && !parseTime(entry.getTimeSlot().getEndTime()).isAfter(preference.getEndTime())))
                .count();
        return Math.round(satisfied * 1000.0 / eligible.size()) / 10.0;
    }

    private AvailabilitySubmissionResponse toSubmissionResponse(
            Faculty faculty, AvailabilitySubmission submission, Long semesterId) {
        List<FacultyAvailability> entries = availabilityService.getByFaculty(faculty.getId(), semesterId);
        List<TimetableEntry> assignments = getAssignments(faculty.getId(), semesterId);
        AvailabilitySubmissionStatus status = submission == null
                ? AvailabilitySubmissionStatus.PENDING : submission.getStatus();
        return new AvailabilitySubmissionResponse(
                faculty.getId(), faculty.getName(), faculty.getEmployeeCode(),
                faculty.getDepartment().getId(), faculty.getDepartment().getName(),
                faculty.getDesignation(), assignments.stream().mapToDouble(AvailabilityWorkflowService::entryHours).sum(),
                faculty.getMaxWeeklyHours(), status,
                submission == null ? null : submission.getSubmittedAt(),
                submission == null ? null : submission.getVerifiedAt(),
                submission == null ? null : submission.getRemarks(), entries.size());
    }

    private AvailabilitySubmission getSubmission(Long facultyId, Long semesterId) {
        return semesterId == null
                ? submissionRepository.findByFacultyIdAndSemesterIsNull(facultyId).orElse(null)
                : submissionRepository.findByFacultyIdAndSemesterId(facultyId, semesterId).orElse(null);
    }

    private AvailabilitySubmission getOrCreateSubmission(Faculty faculty, Long semesterId) {
        AvailabilitySubmission existing = getSubmission(faculty.getId(), semesterId);
        if (existing != null) return existing;
        AvailabilitySubmission submission = new AvailabilitySubmission();
        submission.setFaculty(faculty);
        submission.setSemester(semesterId == null ? null : semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + semesterId)));
        submission.setStatus(AvailabilitySubmissionStatus.PENDING);
        return submission;
    }

    private List<AvailabilitySubmission> findSubmissions(Long semesterId) {
        return semesterId == null ? submissionRepository.findBySemesterIsNull()
                : submissionRepository.findBySemesterId(semesterId);
    }

    private List<TimetableEntry> getAssignments(Long facultyId, Long semesterId) {
        Timetable timetable = getTimetable(semesterId);
        return timetable == null ? List.of()
                : timetableEntryRepository.findByTimetableIdAndFacultyId(timetable.getId(), facultyId);
    }

    private Timetable getTimetable(Long semesterId) {
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .filter(timetable -> semesterId == null
                        || timetable.getAcademicTerm() != null
                                && semesterId.equals(timetable.getAcademicTerm().getId())
                        || timetable.getAcademicTerm() == null
                                && (timetable.getSections().stream()
                                        .anyMatch(section -> section.getSemester() != null
                                                && semesterId.equals(section.getSemester().getId()))
                                        || timetable.getEntries().stream()
                                                .anyMatch(entry -> entry.getSection().getSemester() != null
                                                        && semesterId.equals(
                                                                entry.getSection().getSemester().getId()))))
                .findFirst()
                .orElse(null);
    }

    private void validateSemester(Long semesterId) {
        if (semesterId != null && !semesterRepository.existsById(semesterId)) {
            throw new ResourceNotFoundException("Semester not found with id: " + semesterId);
        }
    }

    private Faculty requireFaculty(Long facultyId) {
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with id: " + facultyId));
    }

    private static boolean isTermApplicable(Semester entrySemester, Long selectedSemesterId) {
        return entrySemester == null || selectedSemesterId == null
                || entrySemester.getId().equals(selectedSemesterId);
    }

    private static boolean isHard(FacultyAvailability entry) {
        return entry.getAvailabilityType() == FacultyAvailabilityType.UNAVAILABLE
                || entry.getAvailabilityType() != FacultyAvailabilityType.PREFERRED
                && entry.getAvailabilityType() != FacultyAvailabilityType.AVAILABLE
                && entry.isHardConstraint();
    }

    private static String noteSuffix(String note) {
        return note == null || note.isBlank() ? "" : " (" + note + ")";
    }

    private static double entryHours(TimetableEntry entry) {
        return Duration.between(parseTime(entry.getTimeSlot().getStartTime()),
                parseTime(entry.getTimeSlot().getEndTime())).toMinutes() / 60.0;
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

    private static String semesterName(Long semesterId) {
        return semesterId == null ? "All terms" : "Semester " + semesterId;
    }

    private static String termName(Semester semester) {
        return semester == null ? "All terms"
                : "Semester " + semester.getSemesterNumber() + " - " + semester.getProgram().getName();
    }

    private static FacultyAvailabilityResponse toAvailabilityResponse(FacultyAvailability availability) {
        return new FacultyAvailabilityResponse(
                availability.getId(), availability.getFaculty().getId(),
                availability.getSemester() == null ? null : availability.getSemester().getId(),
                availability.getDayOfWeek(), availability.getStartTime(), availability.getEndTime(),
                availability.getAvailabilityType(), availability.getNote(), availability.getConstraintPriority(),
                availability.isHardConstraint(), availability.getEffectiveStartDate(), availability.getEffectiveEndDate(),
                availability.getCreatedAt(), availability.getUpdatedAt());
    }

    private static TimeSlotResponse toTimeSlotResponse(TimeSlot slot) {
        return new TimeSlotResponse(slot.getId(), slot.getDayOfWeek(), slot.getPeriodNumber(),
                slot.getStartTime(), slot.getEndTime());
    }

    private static class RoomCsv {
        private static void append(StringBuilder csv, Object... fields) {
            for (int index = 0; index < fields.length; index++) {
                if (index > 0) csv.append(',');
                String value = fields[index] == null ? "" : fields[index].toString();
                csv.append('"').append(value.replace("\"", "\"\"")).append('"');
            }
            csv.append("\r\n");
        }
    }
}
