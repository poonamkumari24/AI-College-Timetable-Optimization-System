package com.timetable_api.service;

import com.timetable_api.dto.request.FacultyRequest;
import com.timetable_api.entity.Department;
import com.timetable_api.entity.Faculty;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.DepartmentRepository;
import com.timetable_api.repository.FacultyAvailabilityRepository;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.FacultySubjectRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FacultyServiceTest {
    @Mock private FacultyRepository facultyRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private FacultySubjectRepository facultySubjectRepository;
    @Mock private FacultyAvailabilityRepository availabilityRepository;
    @Mock private TimetableEntryRepository timetableEntryRepository;
    @Mock private TimetableRepository timetableRepository;

    private AutoCloseable mocks;
    private FacultyService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new FacultyService(
                facultyRepository,
                departmentRepository,
                facultySubjectRepository,
                availabilityRepository,
                timetableEntryRepository,
                timetableRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void createsFacultyWithNormalizedUniqueFieldsAndDepartment() {
        FacultyRequest request = request();
        Department department = new Department();
        department.setName("Computer Science");
        department.setCode("CSE");
        when(facultyRepository.existsByEmail("person@example.edu")).thenReturn(false);
        when(facultyRepository.existsByEmployeeCode("FAC-001")).thenReturn(false);
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(facultyRepository.save(any(Faculty.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Faculty saved = service.createFaculty(request);

        assertEquals("Dr. Example", saved.getName());
        assertEquals("FAC-001", saved.getEmployeeCode());
        assertEquals("person@example.edu", saved.getEmail());
        assertSame(department, saved.getDepartment());
        assertEquals(18, saved.getMaxWeeklyHours());
        verify(facultyRepository).save(saved);
    }

    @Test
    void rejectsDuplicateEmailBeforeSaving() {
        FacultyRequest request = request();
        when(facultyRepository.existsByEmail("person@example.edu")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.createFaculty(request));

        assertTrue(error.getMessage().contains("email is already registered"));
        verify(facultyRepository, never()).save(any());
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectsDuplicateEmployeeCodeBeforeSaving() {
        FacultyRequest request = request();
        when(facultyRepository.existsByEmail("person@example.edu")).thenReturn(false);
        when(facultyRepository.existsByEmployeeCode("FAC-001")).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.createFaculty(request));

        assertTrue(error.getMessage().contains("Employee code is already registered"));
        verify(facultyRepository, never()).save(any());
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectsUnknownDepartment() {
        FacultyRequest request = request();
        when(facultyRepository.existsByEmail("person@example.edu")).thenReturn(false);
        when(facultyRepository.existsByEmployeeCode("FAC-001")).thenReturn(false);
        when(departmentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.createFaculty(request));
        verify(facultyRepository, never()).save(any());
    }

    @Test
    void preventsDeletionWhenFacultyIsReferencedBySavedTimetables() {
        Faculty faculty = new Faculty();
        when(facultyRepository.findById(7L)).thenReturn(Optional.of(faculty));
        when(timetableEntryRepository.existsByFacultyId(7L)).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.deleteFaculty(7L));

        assertTrue(error.getMessage().contains("saved timetable"));
        verify(facultyRepository, never()).delete(any(Faculty.class));
    }

    private static FacultyRequest request() {
        FacultyRequest request = new FacultyRequest();
        request.setName(" Dr. Example ");
        request.setEmployeeCode("fac-001");
        request.setEmail(" Person@Example.edu ");
        request.setDepartmentId(3L);
        request.setMaxWeeklyHours(18);
        return request;
    }
}
