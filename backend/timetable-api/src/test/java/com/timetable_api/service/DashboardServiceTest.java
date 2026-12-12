package com.timetable_api.service;

import com.timetable_api.dto.response.AvailabilitySummaryResponse;
import com.timetable_api.dto.response.TimetableResponse;
import com.timetable_api.dto.response.TimetableValidationResponse;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardServiceTest {
    @Mock private DepartmentRepository departmentRepository;
    @Mock private ProgramRepository programRepository;
    @Mock private SemesterRepository semesterRepository;
    @Mock private SectionRepository sectionRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private FacultyRepository facultyRepository;
    @Mock private RoomService roomService;
    @Mock private AvailabilityWorkflowService availabilityService;
    @Mock private ScheduleDraftRepository draftRepository;
    @Mock private ScheduleOptimizationRunRepository runRepository;
    @Mock private TimetableService timetableService;
    @Mock private TimetableEntryRepository entryRepository;

    private AutoCloseable mocks;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new DashboardService(
                departmentRepository,
                programRepository,
                semesterRepository,
                sectionRepository,
                subjectRepository,
                facultyRepository,
                roomService,
                availabilityService,
                draftRepository,
                runRepository,
                timetableService,
                entryRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void summarizesPersistedPublishedSchedulesAndValidationResults() {
        TimetableResponse published = timetable(19L, "Published Fall", 3, 8);
        when(timetableService.getPublishedTimetables(null, null, null, null, null))
                .thenReturn(List.of(published));
        when(timetableService.validate(19L))
                .thenReturn(new TimetableValidationResponse(false, 2, List.of()));
        when(availabilityService.getSummary(null))
                .thenReturn(new AvailabilitySummaryResponse(3, 5, 1, 0, 0, null, false));
        when(draftRepository.findAll()).thenReturn(List.of());
        when(runRepository.findTopByOrderByIdDesc()).thenReturn(List.of());
        when(facultyRepository.countByDepartment(null)).thenReturn(List.of());
        when(roomService.getAllRooms(null, null, null, null, null, null)).thenReturn(List.of());
        when(entryRepository.countPublishedEntriesByDay(TimetableStatus.PUBLISHED, null))
                .thenReturn(List.<Object[]>of(new Object[] {"MONDAY", 8L}));

        var result = service.getSummary(null);

        assertEquals(8, result.timetable().scheduledSessions());
        assertEquals(2, result.timetable().hardConflictCount());
        assertEquals(19L, result.timetable().latestTimetableId());
        assertFalse(result.timetable().latestValidationPassed());
        assertEquals(2, result.availability().verifiedFaculty());
        assertEquals(2, result.availability().missingSubmissions());
        assertEquals(1, result.sessionsByDay().size());
        verify(timetableService).getPublishedTimetables(null, null, null, null, null);
    }

    @Test
    void returnsHonestEmptyValuesWhenNoDashboardRecordsExist() {
        when(timetableService.getPublishedTimetables(null, null, null, null, null))
                .thenReturn(List.of());
        when(availabilityService.getSummary(null))
                .thenReturn(new AvailabilitySummaryResponse(0, 0, 0, 0, 0, null, false));
        when(draftRepository.findAll()).thenReturn(List.of());
        when(runRepository.findTopByOrderByIdDesc()).thenReturn(List.of());
        when(facultyRepository.countByDepartment(null)).thenReturn(List.of());
        when(roomService.getAllRooms(null, null, null, null, null, null)).thenReturn(List.of());
        when(entryRepository.countPublishedEntriesByDay(TimetableStatus.PUBLISHED, null))
                .thenReturn(List.of());

        var result = service.getSummary(null);

        assertEquals(0, result.timetable().publishedTimetables());
        assertEquals(0, result.timetable().scheduledSessions());
        assertEquals(0, result.facilities().total());
        assertEquals(0, result.scheduling().optimizationRuns());
        assertEquals(0, result.faculty().total());
        assertEquals(0, result.sessionsByDay().size());
        assertTrue(result.timetable().latestValidationPassed() == null);
    }

    @Test
    void rejectsUnknownAcademicTermFilter() {
        when(semesterRepository.existsById(404L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.getSummary(404L));
    }

    private static TimetableResponse timetable(Long id, String name, int version, int entries) {
        return new TimetableResponse(
                id,
                "2025-2026",
                "Fall",
                name,
                null,
                1L,
                5,
                2L,
                "Computer Science",
                3L,
                "Engineering",
                List.of(),
                List.of(),
                "scope",
                "PUBLISHED",
                version,
                null,
                LocalDateTime.now(),
                LocalDateTime.now(),
                LocalDateTime.now(),
                entries);
    }
}
