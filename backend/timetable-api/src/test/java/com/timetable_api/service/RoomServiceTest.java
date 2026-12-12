package com.timetable_api.service;

import com.timetable_api.dto.request.RoomRequest;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.RoomCategory;
import com.timetable_api.entity.RoomStatus;
import com.timetable_api.entity.Section;
import com.timetable_api.entity.Subject;
import com.timetable_api.entity.SubjectType;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.repository.DepartmentRepository;
import com.timetable_api.repository.RoomEquipmentRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoomServiceTest {

    @Mock private RoomRepository roomRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private RoomEquipmentRepository equipmentRepository;
    @Mock private TimetableEntryRepository entryRepository;
    @Mock private TimetableRepository timetableRepository;
    @Mock private TimeSlotRepository timeSlotRepository;

    private AutoCloseable mocks;
    private RoomService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new RoomService(
                roomRepository,
                departmentRepository,
                equipmentRepository,
                entryRepository,
                timetableRepository,
                timeSlotRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void createsFacilityWithNormalizedUniqueCodeAndCategory() {
        RoomRequest request = request();
        request.setCode("  lab-a1  ");
        request.setCategory("SCIENCE_LAB");
        when(roomRepository.existsByCodeIgnoreCase("lab-a1")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var created = service.createRoom(request);

        assertEquals("lab-a1", created.getCode());
        assertEquals(RoomCategory.SCIENCE_LAB.name(), created.getCategory());
        assertTrue(created.getLab());
        assertEquals(RoomStatus.ACTIVE.name(), created.getStatus());
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    void rejectsDuplicateFacilityCodeBeforeSaving() {
        RoomRequest request = request();
        request.setCode("lab-a1");
        when(roomRepository.existsByCodeIgnoreCase("lab-a1")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.createRoom(request));

        assertTrue(error.getMessage().contains("Facility code"));
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    void rejectsCodeMatchingLegacyRoomName() {
        RoomRequest request = request();
        request.setCode("Legacy Room");
        when(roomRepository.existsByCodeIgnoreCase("Legacy Room")).thenReturn(false);
        when(roomRepository.existsByNameIgnoreCase("Legacy Room")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.createRoom(request));
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    void filtersFacilitiesByCategoryLocationCapacityAndEquipmentSearch() {
        Room classroom = room("A-101", 45, RoomCategory.LECTURE_CLASSROOM, "Academic A", "1st Floor");
        Room lab = room("L-04", 80, RoomCategory.COMPUTER_LAB, "IT Pavilion", "Ground Floor");
        when(roomRepository.findAll()).thenReturn(List.of(classroom, lab));
        when(timeSlotRepository.findAll()).thenReturn(List.of());

        List<?> results = service.getAllRooms(
                "L-04",
                "COMPUTER_LAB",
                "IT Pavilion",
                "Ground Floor",
                60,
                100);

        assertEquals(1, results.size());
    }

    @Test
    void refusesToDeleteFacilityReferencedByTimetableEntries() {
        Room room = room("A-101", 45, RoomCategory.LECTURE_CLASSROOM, "Academic A", "1st Floor");
        when(roomRepository.findById(9L)).thenReturn(Optional.of(room));
        when(entryRepository.existsByRoomId(9L)).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.deleteRoom(9L));

        assertTrue(error.getMessage().contains("saved timetable"));
        verify(roomRepository, never()).delete(any(Room.class));
    }

    @Test
    void checksMaintenanceCapacityAndOverlappingBookingsAgainstLatestTimetable() {
        Room room = room("Lab 4", 10, RoomCategory.COMPUTER_LAB, "Science", "Ground Floor");
        room.setStatus(RoomStatus.MAINTENANCE);
        Timetable latest = new Timetable();
        TimetableEntry first = entry("MONDAY", "09:00", "10:00", 15);
        TimetableEntry second = entry("MONDAY", "09:30", "10:30", 8);
        when(roomRepository.findById(9L)).thenReturn(Optional.of(room));
        when(timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED))
                .thenReturn(List.of(latest));
        when(entryRepository.findByTimetableIdAndRoomId(null, 9L)).thenReturn(List.of(first, second));

        var result = service.checkConflicts(9L);

        assertEquals(3, result.getConflicts().size());
        assertTrue(result.getConflicts().stream().anyMatch(conflict -> conflict.getType().equals("FACILITY_UNAVAILABLE")));
        assertTrue(result.getConflicts().stream().anyMatch(conflict -> conflict.getType().equals("CAPACITY")));
        assertTrue(result.getConflicts().stream().anyMatch(conflict -> conflict.getType().equals("OVERLAPPING_BOOKINGS")));
    }

    @Test
    void countsFullDurationOfPublishedMultiPeriodSessions() {
        Room room = room("Lab 4", 30, RoomCategory.COMPUTER_LAB, "Science", "Ground Floor");
        ReflectionTestUtils.setField(room, "id", 9L);
        Timetable published = new Timetable();
        TimetableEntry session = entry("MONDAY", "09:00", "10:00", 15);
        session.setDurationPeriods(2);
        session.getTimeSlot().setPeriodNumber(1);
        session.setRoom(room);
        TimeSlot firstPeriod = period("MONDAY", 1, "09:00", "10:00");
        TimeSlot secondPeriod = period("MONDAY", 2, "10:00", "11:00");
        when(roomRepository.findAll()).thenReturn(List.of(room));
        when(timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED))
                .thenReturn(List.of(published));
        when(entryRepository.findByTimetableId(null)).thenReturn(List.of(session));
        when(timeSlotRepository.findAll()).thenReturn(List.of(firstPeriod, secondPeriod));

        var result = service.getAllRooms(null, null, null, null, null, null);

        assertEquals(2.0, result.get(0).getWeeklyBookedHours());
    }

    private static RoomRequest request() {
        RoomRequest request = new RoomRequest();
        request.setName(" Science Lab A1 ");
        request.setCapacity(24);
        request.setLab(true);
        request.setBuilding("Science Pavilion");
        return request;
    }

    private static Room room(String name, int capacity, RoomCategory category, String building, String floor) {
        Room room = new Room();
        room.setName(name);
        room.setCode(name);
        room.setCapacity(capacity);
        room.setCategory(category);
        room.setBuilding(building);
        room.setFloor(floor);
        room.setStatus(RoomStatus.ACTIVE);
        return room;
    }

    private static TimetableEntry entry(String day, String start, String end, int enrollment) {
        TimetableEntry entry = new TimetableEntry();
        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek(day);
        slot.setStartTime(start);
        slot.setEndTime(end);
        entry.setTimeSlot(slot);

        Section section = new Section();
        section.setName("CSE-A");
        section.setStudentCount(enrollment);
        entry.setSection(section);

        Subject subject = new Subject();
        subject.setCode("CS-101");
        subject.setName("Computer Science");
        subject.setSubjectType(SubjectType.THEORY);
        entry.setSubject(subject);
        return entry;
    }

    private static TimeSlot period(String day, int periodNumber, String start, String end) {
        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek(day);
        slot.setPeriodNumber(periodNumber);
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slot;
    }
}
