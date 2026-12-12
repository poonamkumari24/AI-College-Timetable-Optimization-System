package com.timetable_api.service;

import com.timetable_api.dto.request.RoomEquipmentRequest;
import com.timetable_api.dto.request.RoomRequest;
import com.timetable_api.dto.response.FacilityConflictResponse;
import com.timetable_api.dto.response.FacilitySummaryResponse;
import com.timetable_api.dto.response.FacilityUtilizationResponse;
import com.timetable_api.dto.response.RoomEquipmentResponse;
import com.timetable_api.dto.response.RoomResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.entity.Department;
import com.timetable_api.entity.EquipmentStatus;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.RoomCategory;
import com.timetable_api.entity.RoomEquipment;
import com.timetable_api.entity.RoomStatus;
import com.timetable_api.entity.SubjectType;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.mapper.RoomMapper;
import com.timetable_api.mapper.TimetableEntryMapper;
import com.timetable_api.repository.DepartmentRepository;
import com.timetable_api.repository.RoomEquipmentRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final DepartmentRepository departmentRepository;
    private final RoomEquipmentRepository equipmentRepository;
    private final TimetableEntryRepository entryRepository;
    private final TimetableRepository timetableRepository;
    private final TimeSlotRepository timeSlotRepository;

    public RoomService(
            RoomRepository roomRepository,
            DepartmentRepository departmentRepository,
            RoomEquipmentRepository equipmentRepository,
            TimetableEntryRepository entryRepository,
            TimetableRepository timetableRepository,
            TimeSlotRepository timeSlotRepository) {
        this.roomRepository = roomRepository;
        this.departmentRepository = departmentRepository;
        this.equipmentRepository = equipmentRepository;
        this.entryRepository = entryRepository;
        this.timetableRepository = timetableRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> getAllRooms(
            String search,
            String category,
            String building,
            String floor,
            Integer minCapacity,
            Integer maxCapacity) {
        String query = normalized(search);
        RoomCategory selectedCategory = parseOptionalCategory(category);
        List<TimetableEntry> entries = latestEntries();
        double availableHours = availableWeeklyHours();
        return roomRepository.findAll().stream()
                .filter(room -> selectedCategory == null || categoryOf(room) == selectedCategory)
                .filter(room -> matches(room.getBuilding(), building)
                        || (room.getBuilding() == null && matches(
                                room.getDepartment() == null ? null : room.getDepartment().getName(), building)))
                .filter(room -> matches(room.getFloor(), floor))
                .filter(room -> minCapacity == null || room.getCapacity() >= minCapacity)
                .filter(room -> maxCapacity == null || room.getCapacity() <= maxCapacity)
                .filter(room -> query == null || searchableText(room).contains(query))
                .sorted(Comparator.comparing(Room::getName, String.CASE_INSENSITIVE_ORDER))
                .map(room -> {
                    RoomResponse response = RoomMapper.toResponse(room);
                    List<TimetableEntry> roomEntries = entries.stream()
                            .filter(entry -> entry.getRoom().getId().equals(room.getId()))
                            .toList();
                    response.setWeeklyBookedHours(roundOneDecimal(bookedHours(roomEntries)));
                    response.setWeeklyUtilization(roundOneDecimal(utilizationPercent(roomEntries, availableHours)));
                    response.setAllocatedCourses(roomEntries.stream()
                            .map(entry -> entry.getSubject().getCode())
                            .distinct()
                            .sorted()
                            .toList());
                    return response;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long id) {
        return RoomMapper.toResponse(requireRoom(id));
    }

    @Transactional
    public RoomResponse createRoom(RoomRequest request) {
        Room room = new Room();
        applyRequest(room, request, true);
        return RoomMapper.toResponse(roomRepository.save(room));
    }

    @Transactional
    public RoomResponse updateRoom(Long id, RoomRequest request) {
        Room room = requireRoom(id);
        applyRequest(room, request, false);
        return RoomMapper.toResponse(roomRepository.save(room));
    }

    @Transactional
    public void deleteRoom(Long id) {
        Room room = requireRoom(id);
        if (entryRepository.existsByRoomId(id)) {
            throw new IllegalArgumentException(
                    "This facility is referenced by saved timetable entries. Mark it inactive instead.");
        }
        equipmentRepository.deleteByRoomId(id);
        roomRepository.delete(room);
    }

    @Transactional(readOnly = true)
    public FacilitySummaryResponse getSummary() {
        List<Room> rooms = roomRepository.findAll();
        List<TimetableEntry> entries = latestEntries();
        double availableHours = availableWeeklyHours();
        long classrooms = 0;
        long computerLabs = 0;
        long scienceLabs = 0;
        long auditoriums = 0;
        long other = 0;
        long activeCapacity = 0;
        long underMaintenance = 0;
        long ready = 0;
        long equipmentCount = 0;
        double utilizationTotal = 0;

        for (Room room : rooms) {
            RoomCategory category = categoryOf(room);
            switch (category) {
                case LECTURE_CLASSROOM -> classrooms++;
                case COMPUTER_LAB -> computerLabs++;
                case SCIENCE_LAB -> scienceLabs++;
                case AUDITORIUM -> auditoriums++;
                case TUTORIAL, OTHER -> other++;
            }
            if (isActive(room)) {
                activeCapacity += room.getCapacity() == null ? 0 : room.getCapacity();
            }
            if (room.getStatus() == RoomStatus.MAINTENANCE) {
                underMaintenance++;
            }
            utilizationTotal += utilizationPercent(
                    entries.stream().filter(entry -> entry.getRoom().getId().equals(room.getId())).toList(),
                    availableHours);
            for (RoomEquipment equipment : room.getEquipment()) {
                equipmentCount++;
                if (equipment.getStatus() == EquipmentStatus.ONLINE) {
                    ready++;
                }
            }
        }
        double average = rooms.isEmpty() ? 0 : utilizationTotal / rooms.size();
        return new FacilitySummaryResponse(
                rooms.size(),
                classrooms,
                computerLabs,
                scienceLabs,
                auditoriums,
                other,
                roundOneDecimal(average),
                activeCapacity,
                underMaintenance,
                ready,
                equipmentCount);
    }

    @Transactional(readOnly = true)
    public List<RoomEquipmentResponse> getEquipment(Long roomId) {
        requireRoom(roomId);
        return equipmentRepository.findByRoomIdOrderByIdAsc(roomId).stream()
                .map(equipment -> toEquipmentResponse(equipment, roomId))
                .toList();
    }

    @Transactional
    public RoomEquipmentResponse addEquipment(Long roomId, RoomEquipmentRequest request) {
        Room room = requireRoom(roomId);
        RoomEquipment equipment = new RoomEquipment();
        equipment.setRoom(room);
        applyEquipmentRequest(equipment, request);
        return toEquipmentResponse(equipmentRepository.save(equipment), roomId);
    }

    @Transactional
    public RoomEquipmentResponse updateEquipment(
            Long roomId,
            Long equipmentId,
            RoomEquipmentRequest request) {
        requireRoom(roomId);
        RoomEquipment equipment = equipmentRepository.findByIdAndRoomId(equipmentId, roomId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Equipment not found with id: " + equipmentId));
        applyEquipmentRequest(equipment, request);
        return toEquipmentResponse(equipmentRepository.save(equipment), roomId);
    }

    @Transactional
    public void deleteEquipment(Long roomId, Long equipmentId) {
        requireRoom(roomId);
        RoomEquipment equipment = equipmentRepository.findByIdAndRoomId(equipmentId, roomId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Equipment not found with id: " + equipmentId));
        equipmentRepository.delete(equipment);
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getTimetable(Long roomId) {
        requireRoom(roomId);
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();
        return entriesForRoom(roomId).stream()
                .map(entry -> TimetableEntryMapper.toResponse(entry, timeSlots))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getDailySchedule(Long roomId, String dayOfWeek) {
        String day = dayOfWeek == null || dayOfWeek.isBlank()
                ? java.time.LocalDate.now().getDayOfWeek().name()
                : dayOfWeek.trim();
        return getTimetable(roomId).stream()
                .filter(entry -> entry.getDayOfWeek().equalsIgnoreCase(day)
                        || entry.getDayOfWeek().toLowerCase(Locale.ROOT)
                                .startsWith(day.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(TimetableEntryResponse::getStartTime))
                .toList();
    }

    @Transactional(readOnly = true)
    public FacilityUtilizationResponse getUtilization(Long roomId) {
        requireRoom(roomId);
        List<TimetableEntry> entries = entriesForRoom(roomId);
        double bookedHours = bookedHours(entries);
        double availableHours = availableWeeklyHours();
        return new FacilityUtilizationResponse(
                roomId,
                roundOneDecimal(bookedHours),
                roundOneDecimal(availableHours),
                roundOneDecimal(utilizationPercent(entries, availableHours)),
                entries.stream().map(entry -> entry.getSubject().getId()).distinct().count());
    }

    @Transactional(readOnly = true)
    public FacilityConflictResponse checkConflicts(Long roomId) {
        Room room = requireRoom(roomId);
        List<TimetableEntry> entries = entriesForRoom(roomId);
        List<FacilityConflictResponse.Conflict> conflicts = new ArrayList<>();

        if (room.getStatus() == RoomStatus.MAINTENANCE || room.getStatus() == RoomStatus.INACTIVE) {
            conflicts.add(conflict(
                    "FACILITY_UNAVAILABLE",
                    "Facility is " + room.getStatus().name().toLowerCase(Locale.ROOT) + ".",
                    null,
                    null));
        }

        for (TimetableEntry entry : entries) {
            TimeSlot slot = entry.getTimeSlot();
            LocalTime start = parseTime(slot.getStartTime());
            LocalTime end = parseTime(slot.getEndTime());
            if (start == null || end == null || !start.isBefore(end)) {
                conflicts.add(conflict("INVALID_TIME", "The scheduled time range is invalid.", entry, null));
            }
            Integer enrollment = entry.getSection().getStudentCount();
            if (enrollment != null && room.getCapacity() != null && enrollment > room.getCapacity()) {
                conflicts.add(conflict("CAPACITY", "Section enrollment exceeds facility capacity.", entry, null));
            }
            if (entry.getSubject().getSubjectType() == SubjectType.PRACTICAL_LAB
                    && !Boolean.TRUE.equals(room.getLab())) {
                conflicts.add(conflict("FACILITY_CONSTRAINT", "Practical lab course is assigned to a non-lab facility.",
                        entry, null));
            }
        }

        for (int first = 0; first < entries.size(); first++) {
            for (int second = first + 1; second < entries.size(); second++) {
                TimetableEntry left = entries.get(first);
                TimetableEntry right = entries.get(second);
                if (!left.getTimeSlot().getDayOfWeek().equalsIgnoreCase(right.getTimeSlot().getDayOfWeek())) {
                    continue;
                }
                LocalTime leftStart = parseTime(left.getTimeSlot().getStartTime());
                LocalTime leftEnd = parseTime(left.getTimeSlot().getEndTime());
                LocalTime rightStart = parseTime(right.getTimeSlot().getStartTime());
                LocalTime rightEnd = parseTime(right.getTimeSlot().getEndTime());
                if (validRange(leftStart, leftEnd) && validRange(rightStart, rightEnd)
                        && leftStart.isBefore(rightEnd) && rightStart.isBefore(leftEnd)) {
                    conflicts.add(conflict(
                            "OVERLAPPING_BOOKINGS",
                            "This booking overlaps another course in the same facility.",
                            left,
                            right));
                }
            }
        }
        return new FacilityConflictResponse(roomId, conflicts);
    }

    private void applyRequest(Room room, RoomRequest request, boolean creating) {
        String name = request.getName().trim();
        String code = request.getCode() == null || request.getCode().isBlank()
                ? name
                : request.getCode().trim();
        boolean duplicateCode = creating
                ? roomRepository.existsByCodeIgnoreCase(code) || roomRepository.existsByNameIgnoreCase(code)
                : roomRepository.existsByCodeIgnoreCaseAndIdNot(code, room.getId())
                        || roomRepository.existsByNameIgnoreCaseAndIdNot(code, room.getId());
        if (duplicateCode) {
            throw new IllegalArgumentException("Facility code is already in use.");
        }

        RoomCategory category = request.getCategory() == null || request.getCategory().isBlank()
                ? request.getLab() == null
                        ? (room.getCategory() == null ? RoomCategory.LECTURE_CLASSROOM : room.getCategory())
                        : request.getLab() ? RoomCategory.COMPUTER_LAB : RoomCategory.LECTURE_CLASSROOM
                : parseCategory(request.getCategory());

        room.setName(name);
        room.setCode(code);
        room.setCapacity(request.getCapacity());
        room.setCategory(category);
        if (request.getLab() != null && (request.getCategory() == null || request.getCategory().isBlank())) {
            room.setLab(request.getLab());
        }
        if (request.getBuilding() != null && !request.getBuilding().isBlank()) {
            room.setBuilding(request.getBuilding().trim());
        }
        if (request.getFloor() != null) room.setFloor(blankToNull(request.getFloor()));
        if (request.getWing() != null) room.setWing(blankToNull(request.getWing()));
        if (request.getDescription() != null) room.setDescription(blankToNull(request.getDescription()));
        if (request.getSeatingType() != null) room.setSeatingType(blankToNull(request.getSeatingType()));
        if (request.getMaintenanceNote() != null) room.setMaintenanceNote(blankToNull(request.getMaintenanceNote()));
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            room.setStatus(parseStatus(request.getStatus()));
        } else if (creating) {
            room.setStatus(RoomStatus.ACTIVE);
        }

        if (request.getDepartmentId() != null) {
            Department department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Department not found with id: " + request.getDepartmentId()));
            room.setDepartment(department);
            if (room.getBuilding() == null) {
                room.setBuilding(department.getName());
            }
        }
    }

    private void applyEquipmentRequest(RoomEquipment equipment, RoomEquipmentRequest request) {
        equipment.setName(request.getName().trim());
        equipment.setEquipmentType(blankToNull(request.getEquipmentType()));
        equipment.setStatus(request.getStatus() == null || request.getStatus().isBlank()
                ? EquipmentStatus.ONLINE
                : parseEquipmentStatus(request.getStatus()));
        equipment.setDiagnosticCondition(blankToNull(request.getDiagnosticCondition()));
        equipment.setDiagnosticNotes(blankToNull(request.getDiagnosticNotes()));
        equipment.setLastChecked(java.time.LocalDate.now());
    }

    private Room requireRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    private List<TimetableEntry> latestEntries() {
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .flatMap(timetable -> entryRepository.findByTimetableId(timetable.getId()).stream())
                .toList();
    }

    private List<TimetableEntry> entriesForRoom(Long roomId) {
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .flatMap(timetable -> entryRepository
                        .findByTimetableIdAndRoomId(timetable.getId(), roomId).stream())
                .toList();
    }

    private double availableWeeklyHours() {
        return timeSlotRepository.findAll().stream()
                .mapToDouble(slot -> durationHours(slot.getStartTime(), slot.getEndTime()))
                .sum();
    }

    private double bookedHours(List<TimetableEntry> entries) {
        List<TimeSlot> slots = timeSlotRepository.findAll();
        return entries.stream()
                .mapToDouble(entry -> {
                    int lastPeriod = entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods() - 1;
                    String endTime = slots.stream()
                            .filter(slot -> slot.getDayOfWeek()
                                    .equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())
                                    && slot.getPeriodNumber() == lastPeriod)
                            .map(TimeSlot::getEndTime)
                            .findFirst()
                            .orElse(entry.getTimeSlot().getEndTime());
                    return durationHours(entry.getTimeSlot().getStartTime(), endTime);
                })
                .sum();
    }

    private double utilizationPercent(List<TimetableEntry> entries, double availableHours) {
        return availableHours <= 0 ? 0 : bookedHours(entries) * 100 / availableHours;
    }

    private static double durationHours(String startText, String endText) {
        LocalTime start = parseTime(startText);
        LocalTime end = parseTime(endText);
        return validRange(start, end) ? Duration.between(start, end).toMinutes() / 60.0 : 0;
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException | NullPointerException exception) {
            return null;
        }
    }

    private static boolean validRange(LocalTime start, LocalTime end) {
        return start != null && end != null && start.isBefore(end);
    }

    private static RoomCategory categoryOf(Room room) {
        if (room.getCategory() != null) return room.getCategory();
        return Boolean.TRUE.equals(room.getLab()) ? RoomCategory.COMPUTER_LAB : RoomCategory.LECTURE_CLASSROOM;
    }

    private static boolean isActive(Room room) {
        return room.getStatus() == null || room.getStatus() == RoomStatus.ACTIVE;
    }

    private static String searchableText(Room room) {
        StringBuilder text = new StringBuilder();
        append(text, room.getName());
        append(text, room.getCode());
        append(text, room.getBuilding());
        append(text, room.getFloor());
        append(text, room.getWing());
        append(text, room.getDescription());
        if (room.getDepartment() != null) append(text, room.getDepartment().getName());
        room.getEquipment().forEach(equipment -> append(text, equipment.getName()));
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private static void append(StringBuilder target, String value) {
        if (value != null) target.append(value).append(' ');
    }

    private static boolean matches(String actual, String requested) {
        return requested == null || requested.isBlank()
                || (actual != null && actual.equalsIgnoreCase(requested.trim()));
    }

    private static String normalized(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static RoomCategory parseOptionalCategory(String value) {
        return value == null || value.isBlank() ? null : parseCategory(value);
    }

    private static RoomCategory parseCategory(String value) {
        String category = value.trim().toUpperCase(Locale.ROOT)
                .replace("&", "_")
                .replaceAll("[^A-Z0-9_]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
        return switch (category) {
            case "CLASSROOM", "LECTURE", "LECTURE_ROOM", "LECTURE_CLASSROOMS" -> RoomCategory.LECTURE_CLASSROOM;
            case "COMPUTER_TECHNICAL_LAB", "COMPUTER_TECHNICAL_LABS", "TECHNICAL_LAB" -> RoomCategory.COMPUTER_LAB;
            case "CORE_SCIENCE_HARDWARE_LAB", "CORE_SCIENCE_HARDWARE_LABS", "HARDWARE_LAB" -> RoomCategory.SCIENCE_LAB;
            case "SEMINAR_HALL", "SEMINAR_HALLS", "AUDITORIUMS" -> RoomCategory.AUDITORIUM;
            default -> RoomCategory.valueOf(category);
        };
    }

    private static RoomStatus parseStatus(String value) {
        String status = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        if (status.equals("UNDER_MAINTENANCE")) status = "MAINTENANCE";
        if (status.equals("AVAILABLE")) status = "ACTIVE";
        return RoomStatus.valueOf(status);
    }

    private static EquipmentStatus parseEquipmentStatus(String value) {
        String status = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        if (status.equals("WORKING") || status.equals("CALIBRATED")) status = "ONLINE";
        if (status.equals("SERVICE_REQUIRED")) status = "NEEDS_SERVICE";
        return EquipmentStatus.valueOf(status);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static RoomEquipmentResponse toEquipmentResponse(RoomEquipment equipment, Long roomId) {
        return new RoomEquipmentResponse(
                equipment.getId(),
                roomId,
                equipment.getName(),
                equipment.getEquipmentType(),
                equipment.getStatus().name(),
                equipment.getDiagnosticCondition(),
                equipment.getDiagnosticNotes(),
                equipment.getLastChecked());
    }

    private static FacilityConflictResponse.Conflict conflict(
            String type,
            String message,
            TimetableEntry entry,
            TimetableEntry conflictingEntry) {
        if (entry == null) {
            return new FacilityConflictResponse.Conflict(
                    type, message, null, null, null, null, null, null, null, null);
        }
        return new FacilityConflictResponse.Conflict(
                type,
                message,
                entry.getId(),
                conflictingEntry == null ? null : conflictingEntry.getId(),
                entry.getSubject().getCode(),
                entry.getSubject().getName(),
                entry.getSection().getName(),
                entry.getTimeSlot().getDayOfWeek(),
                entry.getTimeSlot().getStartTime(),
                entry.getTimeSlot().getEndTime());
    }

    private static double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
