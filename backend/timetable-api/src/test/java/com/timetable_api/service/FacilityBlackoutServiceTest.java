package com.timetable_api.service;

import com.timetable_api.entity.FacilityBlackout;
import com.timetable_api.entity.Room;
import com.timetable_api.repository.FacilityBlackoutRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacilityBlackoutServiceTest {
    @Mock private FacilityBlackoutRepository blackoutRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private SemesterRepository semesterRepository;
    @Mock private TimetableRepository timetableRepository;
    @Mock private TimetableEntryRepository timetableEntryRepository;

    private AutoCloseable mocks;
    private FacilityBlackoutService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new FacilityBlackoutService(
                blackoutRepository,
                roomRepository,
                semesterRepository,
                timetableRepository,
                timetableEntryRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void dateBoundBlackoutOnlyConflictsOnWeekdaysWithinItsDateRange() {
        Room room = mock(Room.class);
        when(room.getId()).thenReturn(1L);
        when(room.getName()).thenReturn("Lab");
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

        FacilityBlackout blackout = mock(FacilityBlackout.class);
        when(blackout.getId()).thenReturn(2L);
        when(blackout.getRoom()).thenReturn(room);
        when(blackout.getStartDate()).thenReturn(LocalDate.of(2026, 12, 1));
        when(blackout.getEndDate()).thenReturn(LocalDate.of(2026, 12, 2));
        when(blackout.getStartTime()).thenReturn(LocalTime.of(9, 0));
        when(blackout.getEndTime()).thenReturn(LocalTime.of(10, 0));
        when(blackout.isActive()).thenReturn(true);
        when(blackout.isRecurringWeekly()).thenReturn(false);
        when(blackoutRepository.findAll()).thenReturn(List.of(blackout));
        when(timetableRepository.findFirstByOrderByIdDesc()).thenReturn(Optional.empty());

        assertEquals(0, service.checkConflicts(
                1L, null, "MONDAY", LocalTime.of(9, 0), LocalTime.of(10, 0), null).size());
        assertEquals(1, service.checkConflicts(
                1L, null, "TUESDAY", LocalTime.of(9, 0), LocalTime.of(10, 0), null).size());
    }
}
