package com.timetable_api.service;

import com.timetable_api.dto.request.FacilityBlackoutRequest;
import com.timetable_api.dto.response.AvailabilityConflictResponse;
import com.timetable_api.entity.FacilityBlackout;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.FacilityBlackoutRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacilityBlackoutService {
    private final FacilityBlackoutRepository blackoutRepository;
    private final RoomRepository roomRepository;
    private final SemesterRepository semesterRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public FacilityBlackoutService(
            FacilityBlackoutRepository blackoutRepository,
            RoomRepository roomRepository,
            SemesterRepository semesterRepository,
            TimetableRepository timetableRepository,
            TimetableEntryRepository timetableEntryRepository) {
        this.blackoutRepository = blackoutRepository;
        this.roomRepository = roomRepository;
        this.semesterRepository = semesterRepository;
        this.timetableRepository = timetableRepository;
        this.timetableEntryRepository = timetableEntryRepository;
    }

    @Transactional(readOnly = true)
    public List<FacilityBlackout> getAll(
            Long roomId, Long semesterId, String building, LocalDate date, String dayOfWeek) {
        return blackoutRepository.findAll().stream()
                .filter(item -> roomId == null || item.getRoom().getId().equals(roomId))
                .filter(item -> semesterId == null || item.getSemester() == null
                        || item.getSemester().getId().equals(semesterId))
                .filter(item -> building == null || building.isBlank()
                        || item.getRoom().getBuilding() != null
                        && item.getRoom().getBuilding().equalsIgnoreCase(building))
                .filter(item -> date == null || blackoutCoversDate(item, date))
                .filter(item -> dayOfWeek == null || dayOfWeek.isBlank()
                        || item.getDayOfWeek() == null
                        || item.getDayOfWeek().equalsIgnoreCase(dayOfWeek))
                .sorted((first, second) -> {
                    if (first.getStartDate() == null) return second.getStartDate() == null ? 0 : -1;
                    if (second.getStartDate() == null) return 1;
                    int dateCompare = first.getStartDate().compareTo(second.getStartDate());
                    return dateCompare != 0 ? dateCompare : first.getStartTime().compareTo(second.getStartTime());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public FacilityBlackout getById(Long id) {
        return blackoutRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facility blackout not found with id: " + id));
    }

    @Transactional
    public FacilityBlackout create(FacilityBlackoutRequest request) {
        FacilityBlackout blackout = new FacilityBlackout();
        apply(blackout, request);
        validate(blackout, null);
        return blackoutRepository.save(blackout);
    }

    @Transactional
    public FacilityBlackout update(Long id, FacilityBlackoutRequest request) {
        FacilityBlackout blackout = getById(id);
        apply(blackout, request);
        validate(blackout, id);
        return blackoutRepository.save(blackout);
    }

    @Transactional
    public void delete(Long id) {
        blackoutRepository.delete(getById(id));
    }

    @Transactional(readOnly = true)
    public List<FacilityBlackout> getApplicable(Long semesterId) {
        return blackoutRepository.findAll().stream()
                .filter(FacilityBlackout::isActive)
                .filter(item -> semesterId == null || item.getSemester() == null
                        || item.getSemester().getId().equals(semesterId))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isBlocked(Long roomId, TimeSlot slot, Long semesterId) {
        return getApplicable(semesterId).stream()
                .filter(item -> item.getRoom().getId().equals(roomId))
                .anyMatch(item -> blackoutOverlapsSlot(item, slot));
    }

    @Transactional(readOnly = true)
    public boolean isBlocked(List<FacilityBlackout> blackouts, Long roomId, TimeSlot slot) {
        return blackouts.stream()
                .filter(FacilityBlackout::isActive)
                .filter(item -> item.getRoom().getId().equals(roomId))
                .anyMatch(item -> blackoutOverlapsSlot(item, slot));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityConflictResponse> checkConflicts(
            Long roomId, Long semesterId, String dayOfWeek, LocalTime startTime, LocalTime endTime, Long excludeId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + roomId));
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("The requested room interval must have a valid start and end time.");
        }
        String day = dayOfWeek.toUpperCase(Locale.ROOT);
        if (!validDay(day)) throw new IllegalArgumentException("Day of week is invalid.");

        List<AvailabilityConflictResponse> conflicts = new java.util.ArrayList<>();
        for (FacilityBlackout blackout : getAll(roomId, semesterId, null, null, day)) {
            if (!blackout.isActive() || blackout.getId().equals(excludeId)
                    || !blackoutCoversDay(blackout, day)) continue;
            if (overlaps(startTime, endTime, blackout.getStartTime(), blackout.getEndTime())) {
                conflicts.add(new AvailabilityConflictResponse("room", roomId, room.getName(), day,
                        startTime.toString(), endTime.toString(), "FACILITY_BLACKOUT",
                        "The facility overlaps an active " + blackout.getBlackoutType() + " blackout."));
            }
        }
        Timetable timetable = semesterId == null
                ? timetableRepository.findFirstByOrderByIdDesc().orElse(null)
                : timetableRepository.findFirstByAcademicTermIdOrderByIdDesc(semesterId)
                        .orElseGet(() -> timetableRepository.findFirstByOrderByIdDesc().orElse(null));
        if (timetable != null) {
            for (TimetableEntry entry : timetableEntryRepository.findByTimetableIdAndRoomId(timetable.getId(), roomId)) {
                TimeSlot slot = entry.getTimeSlot();
                if (slot.getDayOfWeek().equalsIgnoreCase(day)
                        && overlaps(startTime, endTime, parseTime(slot.getStartTime()), parseTime(slot.getEndTime()))) {
                    conflicts.add(new AvailabilityConflictResponse("room", roomId, room.getName(), day,
                            startTime.toString(), endTime.toString(), "TIMETABLE_BOOKING",
                            "The facility has a saved timetable booking at "
                                    + slot.getStartTime() + "–" + slot.getEndTime() + "."));
                }
            }
        }
        return conflicts;
    }

    @Transactional(readOnly = true)
    public void validateRoomAssignment(Room room, TimeSlot slot, Long semesterId) {
        if (isBlocked(room.getId(), slot, semesterId)) {
            throw new IllegalArgumentException("The selected facility is blocked during this time slot.");
        }
    }

    private void apply(FacilityBlackout blackout, FacilityBlackoutRequest request) {
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + request.roomId()));
        blackout.setRoom(room);
        if (request.semesterId() == null) {
            blackout.setSemester(null);
        } else {
            Semester semester = semesterRepository.findById(request.semesterId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Semester not found with id: " + request.semesterId()));
            blackout.setSemester(semester);
        }
        blackout.setBlackoutType(request.blackoutType());
        blackout.setStartDate(request.startDate());
        blackout.setEndDate(request.endDate());
        blackout.setDayOfWeek(request.dayOfWeek() == null || request.dayOfWeek().isBlank()
                ? null : request.dayOfWeek().toUpperCase(Locale.ROOT));
        blackout.setStartTime(request.startTime());
        blackout.setEndTime(request.endTime());
        blackout.setRecurringWeekly(Boolean.TRUE.equals(request.recurringWeekly()));
        blackout.setActive(request.active() == null || request.active());
        blackout.setReason(request.reason());
        blackout.setMaintenanceDetails(request.maintenanceDetails());
    }

    private void validate(FacilityBlackout blackout, Long excludeId) {
        if (blackout.getStartTime() == null || blackout.getEndTime() == null
                || !blackout.getStartTime().isBefore(blackout.getEndTime())) {
            throw new IllegalArgumentException("Blackout start time must be earlier than end time.");
        }
        if (blackout.getStartDate() != null && blackout.getEndDate() != null
                && blackout.getStartDate().isAfter(blackout.getEndDate())) {
            throw new IllegalArgumentException("Blackout start date must be on or before its end date.");
        }
        if (blackout.isRecurringWeekly()) {
            if (blackout.getDayOfWeek() == null) {
                throw new IllegalArgumentException("A recurring weekly blackout requires a day of week.");
            }
            if (!validDay(blackout.getDayOfWeek())) {
                throw new IllegalArgumentException("Blackout day of week is invalid.");
            }
        } else if (blackout.getStartDate() == null || blackout.getEndDate() == null) {
            throw new IllegalArgumentException("A one-time blackout requires start and end dates.");
        }
        if (!blackout.isActive()) return;

        for (FacilityBlackout existing : blackoutRepository.findByRoomIdOrderByStartDateAscStartTimeAsc(
                blackout.getRoom().getId())) {
            if (existing.getId().equals(excludeId) || !existing.isActive()
                    || !sameTerm(existing, blackout)
                    || !overlappingDays(existing, blackout)
                    || !overlaps(existing.getStartTime(), existing.getEndTime(),
                    blackout.getStartTime(), blackout.getEndTime())) {
                continue;
            }
            throw new IllegalArgumentException("This blackout overlaps an existing active facility blackout.");
        }

        Timetable timetable = blackout.getSemester() == null
                ? timetableRepository.findFirstByOrderByIdDesc().orElse(null)
                : timetableRepository.findFirstByAcademicTermIdOrderByIdDesc(blackout.getSemester().getId())
                        .orElseGet(() -> timetableRepository.findFirstByOrderByIdDesc().orElse(null));
        if (timetable == null) return;
        for (TimetableEntry entry : timetableEntryRepository.findByTimetableIdAndRoomId(
                timetable.getId(), blackout.getRoom().getId())) {
            if (blackoutCoversDay(blackout, entry.getTimeSlot().getDayOfWeek())
                    && overlaps(parseTime(entry.getTimeSlot().getStartTime()),
                    parseTime(entry.getTimeSlot().getEndTime()),
                    blackout.getStartTime(), blackout.getEndTime())) {
                throw new IllegalArgumentException("Blackout conflicts with a saved room booking for "
                        + entry.getTimeSlot().getDayOfWeek() + " "
                        + entry.getTimeSlot().getStartTime() + "–" + entry.getTimeSlot().getEndTime() + ".");
            }
        }
    }

    private static boolean sameTerm(FacilityBlackout first, FacilityBlackout second) {
        if (first.getSemester() == null || second.getSemester() == null) {
            return first.getSemester() == null && second.getSemester() == null;
        }
        return first.getSemester().getId().equals(second.getSemester().getId());
    }

    private static boolean overlappingDays(FacilityBlackout first, FacilityBlackout second) {
        if (first.isRecurringWeekly() && second.isRecurringWeekly()) {
            return first.getDayOfWeek().equalsIgnoreCase(second.getDayOfWeek());
        }
        if (first.isRecurringWeekly()) return blackoutCoversDay(second, first.getDayOfWeek());
        if (second.isRecurringWeekly()) return blackoutCoversDay(first, second.getDayOfWeek());
        LocalDate start = first.getStartDate().isAfter(second.getStartDate())
                ? first.getStartDate() : second.getStartDate();
        LocalDate end = first.getEndDate().isBefore(second.getEndDate())
                ? first.getEndDate() : second.getEndDate();
        return !start.isAfter(end);
    }

    private static boolean blackoutCoversDate(FacilityBlackout blackout, LocalDate date) {
        if (blackout.isRecurringWeekly()) {
            return blackout.getDayOfWeek().equalsIgnoreCase(date.getDayOfWeek().name())
                    && (blackout.getStartDate() == null || !date.isBefore(blackout.getStartDate()))
                    && (blackout.getEndDate() == null || !date.isAfter(blackout.getEndDate()));
        }
        return !date.isBefore(blackout.getStartDate()) && !date.isAfter(blackout.getEndDate());
    }

    private static boolean blackoutCoversDay(FacilityBlackout blackout, String day) {
        if (blackout.getDayOfWeek() != null) {
            return blackout.getDayOfWeek().equalsIgnoreCase(day);
        }
        if (blackout.getStartDate() == null || blackout.getEndDate() == null) return false;
        DayOfWeek target = DayOfWeek.valueOf(day.toUpperCase(Locale.ROOT));
        int offset = Math.floorMod(target.getValue() - blackout.getStartDate().getDayOfWeek().getValue(), 7);
        return !blackout.getStartDate().plusDays(offset).isAfter(blackout.getEndDate());
    }

    private static boolean blackoutOverlapsSlot(FacilityBlackout blackout, TimeSlot slot) {
        return blackoutCoversDay(blackout, slot.getDayOfWeek())
                && overlaps(parseTime(slot.getStartTime()), parseTime(slot.getEndTime()),
                blackout.getStartTime(), blackout.getEndTime());
    }

    private static boolean validDay(String day) {
        try {
            DayOfWeek.valueOf(day.toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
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
