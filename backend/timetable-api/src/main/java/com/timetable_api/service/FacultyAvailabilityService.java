package com.timetable_api.service;

import com.timetable_api.dto.request.FacultyAvailabilityRequest;
import com.timetable_api.entity.Faculty;
import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyStatus;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.FacultyAvailabilityType;
import com.timetable_api.entity.AvailabilitySubmission;
import com.timetable_api.entity.AvailabilitySubmissionStatus;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.FacultyAvailabilityRepository;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.AvailabilitySubmissionRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import com.timetable_api.dto.request.FacultyAvailabilityDraftRequest;
import com.timetable_api.dto.request.FacultyAvailabilityRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class FacultyAvailabilityService {
    private final FacultyAvailabilityRepository availabilityRepository;
    private final FacultyRepository facultyRepository;
    private final SemesterRepository semesterRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AvailabilitySubmissionRepository submissionRepository;
    private final SchedulingConstraintService constraintService;

    public FacultyAvailabilityService(FacultyAvailabilityRepository availabilityRepository,
                                      FacultyRepository facultyRepository,
                                      SemesterRepository semesterRepository,
                                      TimetableRepository timetableRepository,
                                      TimetableEntryRepository timetableEntryRepository,
                                      AvailabilitySubmissionRepository submissionRepository,
                                      SchedulingConstraintService constraintService) {
        this.availabilityRepository = availabilityRepository;
        this.facultyRepository = facultyRepository;
        this.semesterRepository = semesterRepository;
        this.timetableRepository = timetableRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.submissionRepository = submissionRepository;
        this.constraintService = constraintService;
    }

    @Transactional(readOnly = true)
    public List<FacultyAvailability> getByFaculty(Long facultyId) {
        requireFaculty(facultyId);
        return availabilityRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(facultyId);
    }

    @Transactional(readOnly = true)
    public List<FacultyAvailability> getByFaculty(Long facultyId, Long semesterId) {
        requireFaculty(facultyId);
        if (semesterId == null) {
            return availabilityRepository.findByFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(facultyId);
        }
        semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + semesterId));
        return availabilityRepository.findByFacultyIdAndSemesterIdOrFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(
                facultyId, semesterId, facultyId);
    }

    @Transactional(readOnly = true)
    public List<FacultyAvailability> getAll() {
        return availabilityRepository.findAllByOrderByFacultyIdAscDayOfWeekAscStartTimeAsc();
    }

    @Transactional(readOnly = true)
    public void validateScheduling(Faculty faculty, TimeSlot slot) {
        validateScheduling(faculty, slot, null);
    }

    @Transactional(readOnly = true)
    public void validateScheduling(Faculty faculty, TimeSlot slot, Long semesterId) {
        if (faculty.getStatus() != FacultyStatus.ACTIVE) {
            throw new IllegalArgumentException("Inactive faculty cannot be assigned to a timetable.");
        }
        List<FacultyAvailability> windows = semesterId == null
                ? availabilityRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(faculty.getId())
                : getByFaculty(faculty.getId(), semesterId);
        if (!TimetableSolverService.isFacultyAvailable(slot, 1, List.of(slot), windows)) {
            throw new IllegalArgumentException(
                    "The selected time slot conflicts with a hard faculty availability constraint.");
        }
        validateInstitutionalRules(slot, constraintService.getCurrent());
    }

    @Transactional
    public FacultyAvailability create(Long facultyId, FacultyAvailabilityRequest request) {
        Faculty faculty = requireFaculty(facultyId);
        validateInterval(facultyId, request, null);
        FacultyAvailability availability = new FacultyAvailability();
        availability.setFaculty(faculty);
        apply(availability, request);
        return availabilityRepository.save(availability);
    }

    @Transactional
    public FacultyAvailability update(Long id, FacultyAvailabilityRequest request) {
        FacultyAvailability availability = availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty availability not found with id: " + id));
        if (request.getSemesterId() == null && availability.getSemester() != null) {
            request.setSemesterId(availability.getSemester().getId());
        }
        validateInterval(availability.getFaculty().getId(), request, id);
        apply(availability, request);
        return availabilityRepository.save(availability);
    }

    @Transactional
    public void delete(Long id) {
        FacultyAvailability availability = availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty availability not found with id: " + id));
        availabilityRepository.delete(availability);
    }

    @Transactional
    public List<FacultyAvailability> saveDraft(Long facultyId, FacultyAvailabilityDraftRequest draft) {
        Faculty faculty = requireFaculty(facultyId);
        if (draft.semesterId() != null) {
            semesterRepository.findById(draft.semesterId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Semester not found with id: " + draft.semesterId()));
        }

        List<FacultyAvailability> current = draft.semesterId() == null
                ? availabilityRepository.findByFacultyIdAndSemesterIsNull(facultyId)
                : availabilityRepository.findByFacultyIdAndSemesterIdOrFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(
                        facultyId, draft.semesterId(), facultyId);
        Set<Long> retainedIds = new HashSet<>();
        List<FacultyAvailability> saved = new ArrayList<>();

        for (FacultyAvailabilityRequest item : draft.entries()) {
            if (item.getId() != null && !retainedIds.add(item.getId())) {
                throw new IllegalArgumentException("The draft contains a duplicate availability id.");
            }
            if (item.getId() != null && current.stream().noneMatch(entry -> entry.getId().equals(item.getId()))) {
                throw new IllegalArgumentException(
                        "The draft contains an availability entry outside the selected faculty or term.");
            }
        }

        for (FacultyAvailability existing : current) {
            boolean scopedToSelectedSemester = draft.semesterId() == null
                    ? existing.getSemester() == null
                    : existing.getSemester() != null
                    && draft.semesterId().equals(existing.getSemester().getId());
            if (scopedToSelectedSemester && !retainedIds.contains(existing.getId())) {
                availabilityRepository.delete(existing);
            }
        }
        availabilityRepository.flush();

        for (FacultyAvailabilityRequest item : draft.entries()) {
            if (item.getId() != null) {
                FacultyAvailability existing = current.stream()
                        .filter(entry -> entry.getId().equals(item.getId()))
                        .findFirst()
                        .orElseThrow();
                item.setSemesterId(existing.getSemester() == null ? null : existing.getSemester().getId());
                saved.add(update(existing.getId(), item));
            } else {
                item.setSemesterId(draft.semesterId());
                saved.add(create(facultyId, item));
            }
        }

        submissionRepository.findByFacultyIdAndSemesterId(facultyId, draft.semesterId()).ifPresent(submission -> {
            if (submission.getStatus() == AvailabilitySubmissionStatus.SUBMITTED
                    || submission.getStatus() == AvailabilitySubmissionStatus.VERIFIED) {
                submission.setStatus(AvailabilitySubmissionStatus.PENDING);
                submission.setSubmittedAt(null);
                submission.setVerifiedAt(null);
                submission.setRemarks("Draft changed after submission; resubmission is required.");
                submissionRepository.save(submission);
            }
        });
        if (draft.semesterId() == null) {
            submissionRepository.findByFacultyIdAndSemesterIsNull(facultyId).ifPresent(submission -> {
                if (submission.getStatus() == AvailabilitySubmissionStatus.SUBMITTED
                        || submission.getStatus() == AvailabilitySubmissionStatus.VERIFIED) {
                    submission.setStatus(AvailabilitySubmissionStatus.PENDING);
                    submission.setSubmittedAt(null);
                    submission.setVerifiedAt(null);
                    submission.setRemarks("Draft changed after submission; resubmission is required.");
                    submissionRepository.save(submission);
                }
            });
        }
        return saved;
    }

    private Faculty requireFaculty(Long facultyId) {
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with id: " + facultyId));
    }

    private void validateInterval(Long facultyId, FacultyAvailabilityRequest request, Long excludeId) {
        if (request.getStartTime() == null || request.getEndTime() == null
                || request.getDayOfWeek() == null || request.getAvailabilityType() == null) {
            throw new IllegalArgumentException("Day, time interval, and availability type are required.");
        }
        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw new IllegalArgumentException("Availability start time must be earlier than end time.");
        }
        if (request.getEffectiveStartDate() != null && request.getEffectiveEndDate() != null
                && request.getEffectiveStartDate().isAfter(request.getEffectiveEndDate())) {
            throw new IllegalArgumentException("Effective start date must be on or before the end date.");
        }
        int priority = request.getConstraintPriority() == null ? 5 : request.getConstraintPriority();
        if (priority < 1 || priority > 10) {
            throw new IllegalArgumentException("Constraint priority must be between 1 and 10.");
        }
        String day = request.getDayOfWeek().toUpperCase();
        Long semesterId = request.getSemesterId();
        if (semesterId != null) {
            semesterRepository.findById(semesterId)
                    .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + semesterId));
        }
        List<FacultyAvailability> current = semesterId == null
                ? availabilityRepository.findByFacultyIdAndSemesterIsNull(facultyId)
                : availabilityRepository.findByFacultyIdAndSemesterIdOrFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(
                        facultyId, semesterId, facultyId);
        boolean hard = hardConstraintFor(request);
        for (FacultyAvailability existing : current) {
            if (existing.getId().equals(excludeId)
                    || !existing.getDayOfWeek().equalsIgnoreCase(day)
                    || !request.getStartTime().isBefore(existing.getEndTime())
                    || !request.getEndTime().isAfter(existing.getStartTime())) {
                continue;
            }
            if (hard && existing.isHardConstraint()
                    || request.getAvailabilityType() == existing.getAvailabilityType()) {
                throw new IllegalArgumentException(
                        "This interval overlaps an existing " + existing.getAvailabilityType()
                                + " constraint for the faculty member.");
            }
        }
        request.setDayOfWeek(day);
    }

    private void apply(FacultyAvailability availability, FacultyAvailabilityRequest request) {
        if (request.getSemesterId() != null) {
            availability.setSemester(semesterRepository.findById(request.getSemesterId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Semester not found with id: " + request.getSemesterId())));
        } else {
            availability.setSemester(null);
        }
        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setAvailabilityType(request.getAvailabilityType());
        availability.setNote(request.getNote());
        availability.setConstraintPriority(request.getConstraintPriority() == null ? 5 : request.getConstraintPriority());
        availability.setHardConstraint(hardConstraintFor(request));
        availability.setEffectiveStartDate(request.getEffectiveStartDate());
        availability.setEffectiveEndDate(request.getEffectiveEndDate());
    }

    private static boolean hardConstraintFor(FacultyAvailabilityRequest request) {
        if (request.getAvailabilityType() == FacultyAvailabilityType.PREFERRED) return false;
        if (request.getHardConstraint() != null) return request.getHardConstraint();
        return request.getAvailabilityType() == FacultyAvailabilityType.UNAVAILABLE
                || request.getAvailabilityType() == FacultyAvailabilityType.PROTECTED_RESEARCH
                || request.getAvailabilityType() == FacultyAvailabilityType.OFFICE_HOURS
                || request.getAvailabilityType() == FacultyAvailabilityType.DEPARTMENT_MEETING;
    }

    private static void validateInstitutionalRules(TimeSlot slot, com.timetable_api.entity.SchedulingConstraintConfig config) {
        LocalTime start = parseTime(slot.getStartTime());
        LocalTime end = parseTime(slot.getEndTime());
        if (config.isMandatoryBreakEnabled() && config.isHardBreakConstraint()
                && start.isBefore(config.getBreakEnd()) && config.getBreakStart().isBefore(end)) {
            throw new IllegalArgumentException("The selected time slot overlaps the mandatory institutional break.");
        }
        if ("FRIDAY".equalsIgnoreCase(slot.getDayOfWeek())
                && config.isFridayBlackoutEnabled() && config.isHardFridayConstraint()
                && end.isAfter(config.getFridayLatestEnd())) {
            throw new IllegalArgumentException("The selected time slot is after Friday's configured scheduling cutoff.");
        }
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (java.time.format.DateTimeParseException exception) {
            return LocalTime.parse(value, java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US));
        }
    }
}
