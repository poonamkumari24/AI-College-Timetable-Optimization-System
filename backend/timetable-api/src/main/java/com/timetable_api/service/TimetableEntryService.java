package com.timetable_api.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.timetable_api.dto.request.TimetableEntryRequest;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.RoomStatus;
import com.timetable_api.entity.AssignmentSource;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.entity.SubjectType;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.mapper.TimetableEntryMapper;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.SectionRepository;
import com.timetable_api.repository.SubjectRepository;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;


@Service
public class TimetableEntryService {

    private final TimetableEntryRepository entryRepository;
    private final TimetableRepository timetableRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final RoomRepository roomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final FacultyAvailabilityService facultyAvailabilityService;
    private final FacilityBlackoutService facilityBlackoutService;

    public TimetableEntryService(
            TimetableEntryRepository entryRepository,
            TimetableRepository timetableRepository,
            SectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            FacultyRepository facultyRepository,
            RoomRepository roomRepository,
            TimeSlotRepository timeSlotRepository,
            FacultyAvailabilityService facultyAvailabilityService,
            FacilityBlackoutService facilityBlackoutService
    ) {
        this.entryRepository = entryRepository;
        this.timetableRepository = timetableRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.roomRepository = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.facultyAvailabilityService = facultyAvailabilityService;
        this.facilityBlackoutService = facilityBlackoutService;
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getAllEntries() {
        List<com.timetable_api.entity.TimeSlot> timeSlots = timeSlotRepository.findAll();
        return entryRepository.findAll()
                .stream()
                .map(entry -> TimetableEntryMapper.toResponse(entry, timeSlots))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getLatestEntriesByFaculty(Long facultyId) {
        List<com.timetable_api.entity.TimeSlot> timeSlots = timeSlotRepository.findAll();
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .flatMap(timetable -> entryRepository
                        .findByTimetableIdAndFacultyId(timetable.getId(), facultyId).stream())
                .map(entry -> TimetableEntryMapper.toResponse(entry, timeSlots))
                .toList();
    }

    @Transactional(readOnly = true)
    public TimetableEntryResponse getEntryById(Long id) {
        TimetableEntry entry = entryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Timetable entry not found with id: " + id));

        return TimetableEntryMapper.toResponse(entry, timeSlotRepository.findAll());
    }

    @Transactional
    public TimetableEntryResponse createEntry(
            TimetableEntryRequest request
    ) {
        TimetableEntry entry = new TimetableEntry();

        entry.setTimetable(timetableRepository.findById(request.getTimetableId())
                .orElseThrow(() -> new ResourceNotFoundException(
        "Timetable not found with id: " + request.getTimetableId())));
        requireDraft(entry.getTimetable());

        entry.setSection(sectionRepository.findById(request.getSectionId())
               .orElseThrow(() -> new ResourceNotFoundException(
        "Section not found with id: " + request.getSectionId())));

        entry.setSubject(subjectRepository.findById(request.getSubjectId())
               .orElseThrow(() -> new ResourceNotFoundException(
        "Subject not found with id: " + request.getSubjectId())));
        entry.setDurationPeriods(entry.getSubject().getSessionDurationPeriods() == null
                ? 1 : entry.getSubject().getSessionDurationPeriods());
        entry.setSessionType(entry.getSubject().getSubjectType());
        entry.setAssignmentSource(AssignmentSource.MANUAL);

        entry.setFaculty(facultyRepository.findById(request.getFacultyId())
               .orElseThrow(() -> new ResourceNotFoundException(
        "Faculty not found with id: " + request.getFacultyId())));

        entry.setRoom(roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException(
        "Room not found with id: " + request.getRoomId())));

        entry.setTimeSlot(timeSlotRepository.findById(request.getTimeSlotId())
              .orElseThrow(() -> new ResourceNotFoundException(
        "Time slot not found with id: " + request.getTimeSlotId())));

        validateRoomForEntry(entry.getRoom(), entry.getSection(), entry.getSubject());
        Long semesterId = entry.getTimetable().getAcademicTerm() == null
                ? null : entry.getTimetable().getAcademicTerm().getId();
        validateAvailability(entry, semesterId);
        checkConflicts(entry, null);
        TimetableEntry savedEntry = entryRepository.save(entry);

        return TimetableEntryMapper.toResponse(savedEntry, timeSlotRepository.findAll());
    }

    @Transactional
    public TimetableEntryResponse updateEntry(
            Long id,
            TimetableEntryRequest request
    ) {
        TimetableEntry entry = entryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Timetable entry not found with id: " + id));

        requireDraft(entry.getTimetable());
        Timetable targetTimetable = timetableRepository.findById(request.getTimetableId())
                .orElseThrow(() -> new ResourceNotFoundException("Timetable not found"));
        requireDraft(targetTimetable);

        entry.setTimetable(targetTimetable);

        entry.setSection(sectionRepository.findById(request.getSectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Section not found")));

        entry.setSubject(subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found")));
        entry.setDurationPeriods(entry.getSubject().getSessionDurationPeriods() == null
                ? 1 : entry.getSubject().getSessionDurationPeriods());
        entry.setSessionType(entry.getSubject().getSubjectType());
        entry.setAssignmentSource(AssignmentSource.MANUAL);

        entry.setFaculty(facultyRepository.findById(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found")));

        entry.setRoom(roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found")));

        entry.setTimeSlot(timeSlotRepository.findById(request.getTimeSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Time slot not found")));

        validateRoomForEntry(entry.getRoom(), entry.getSection(), entry.getSubject());
        Long semesterId = entry.getTimetable().getAcademicTerm() == null
                ? null : entry.getTimetable().getAcademicTerm().getId();
        validateAvailability(entry, semesterId);
        checkConflicts(entry, id);
        TimetableEntry updatedEntry = entryRepository.save(entry);

        return TimetableEntryMapper.toResponse(updatedEntry, timeSlotRepository.findAll());
    }

    @Transactional
    public void deleteEntry(Long id) {
        TimetableEntry entry = entryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Timetable entry not found with id: " + id));

        requireDraft(entry.getTimetable());
        entryRepository.delete(entry);
    }

private static void validateRoomForEntry(Room room, com.timetable_api.entity.Section section,
                                         com.timetable_api.entity.Subject subject) {
    if (room.getStatus() != null && room.getStatus() != RoomStatus.ACTIVE) {
        throw new IllegalArgumentException("The selected facility is not active and cannot be scheduled.");
    }
    if (section.getStudentCount() != null
            && (room.getCapacity() == null || room.getCapacity() < section.getStudentCount())) {
        throw new IllegalArgumentException("The selected facility capacity is below the section enrollment.");
    }
    if ((subject.getSubjectType() == SubjectType.PRACTICAL_LAB
            || subject.getSessionDurationPeriods() != null && subject.getSessionDurationPeriods() > 1)
            && !Boolean.TRUE.equals(room.getLab())) {
        throw new IllegalArgumentException("Multi-period and practical lab classes require a laboratory facility.");
    }
}

private static void requireDraft(Timetable timetable) {
    if (timetable.getStatus() != TimetableStatus.DRAFT) {
        throw new IllegalArgumentException(
                "Published timetable versions are immutable. Create a scheduling revision to make changes.");
    }
}

private void validateAvailability(TimetableEntry entry, Long semesterId) {
    int duration = entry.getDurationPeriods();
    for (int offset = 0; offset < duration; offset++) {
        int period = entry.getTimeSlot().getPeriodNumber() + offset;
        com.timetable_api.entity.TimeSlot slot = timeSlotRepository.findAll().stream()
                .filter(item -> item.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())
                        && item.getPeriodNumber() == period)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "A required consecutive period is not configured."));
        facultyAvailabilityService.validateScheduling(entry.getFaculty(), slot, semesterId);
        facilityBlackoutService.validateRoomAssignment(entry.getRoom(), slot, semesterId);
    }
}

private void checkConflicts(TimetableEntry candidate, Long excludedId) {
    Timetable timetable = candidate.getTimetable();
    for (TimetableEntry existing : entryRepository.findByTimetableId(timetable.getId())) {
        if (excludedId != null && excludedId.equals(existing.getId())) continue;
        if (!overlaps(candidate, existing)) continue;
        if (candidate.getSection().getId().equals(existing.getSection().getId())) {
            throw new IllegalArgumentException(
                    "Scheduling conflict: this section already has an overlapping class.");
        }
        if (candidate.getFaculty().getId().equals(existing.getFaculty().getId())) {
            throw new IllegalArgumentException(
                    "Scheduling conflict: this faculty member has an overlapping class.");
        }
        if (candidate.getRoom().getId().equals(existing.getRoom().getId())) {
            throw new IllegalArgumentException(
                    "Scheduling conflict: this room has an overlapping class.");
        }
    }
}

private boolean overlaps(TimetableEntry first, TimetableEntry second) {
    if (!first.getTimeSlot().getDayOfWeek().equalsIgnoreCase(second.getTimeSlot().getDayOfWeek())) {
        return false;
    }
    try {
        java.time.LocalTime firstStart = java.time.LocalTime.parse(first.getTimeSlot().getStartTime());
        java.time.LocalTime firstEnd = endTime(first);
        java.time.LocalTime secondStart = java.time.LocalTime.parse(second.getTimeSlot().getStartTime());
        java.time.LocalTime secondEnd = endTime(second);
        return firstStart.isBefore(firstEnd) && secondStart.isBefore(secondEnd)
                && firstStart.isBefore(secondEnd) && secondStart.isBefore(firstEnd);
    } catch (java.time.format.DateTimeParseException exception) {
        throw new IllegalArgumentException("Scheduling conflict: a time slot contains an invalid time range.");
    }
}

private java.time.LocalTime endTime(TimetableEntry entry) {
    int lastPeriod = entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods() - 1;
    return timeSlotRepository.findAll().stream()
            .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())
                    && slot.getPeriodNumber() == lastPeriod)
            .findFirst()
            .map(slot -> java.time.LocalTime.parse(slot.getEndTime()))
            .orElseThrow(() -> new IllegalArgumentException(
                    "A required consecutive period is not configured."));
}
}