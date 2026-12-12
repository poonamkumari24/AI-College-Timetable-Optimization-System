package com.timetable_api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timetable_api.dto.request.GenerateTimetableRequest;
import com.timetable_api.entity.DraftAssignment;
import com.timetable_api.entity.Faculty;
import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyStatus;
import com.timetable_api.entity.FacultySubject;
import com.timetable_api.entity.FacultyTeachingAssignment;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.RoomStatus;
import com.timetable_api.entity.ScheduleDraft;
import com.timetable_api.entity.SchedulingConstraintConfig;
import com.timetable_api.entity.Section;
import com.timetable_api.entity.SectionSubject;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.Subject;
import com.timetable_api.entity.SubjectType;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.repository.DraftAssignmentRepository;
import com.timetable_api.repository.FacultyAvailabilityRepository;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.FacultySubjectRepository;
import com.timetable_api.repository.FacultyTeachingAssignmentRepository;
import com.timetable_api.repository.RoomRepository;
import com.timetable_api.repository.SectionRepository;
import com.timetable_api.repository.SectionSubjectRepository;
import com.timetable_api.repository.SemesterRepository;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TimetableSolverDraftTest {
    private final SectionRepository sectionRepository = mock(SectionRepository.class);
    private final SectionSubjectRepository sectionSubjectRepository = mock(SectionSubjectRepository.class);
    private final FacultySubjectRepository facultySubjectRepository = mock(FacultySubjectRepository.class);
    private final FacultyTeachingAssignmentRepository facultyTeachingAssignmentRepository =
            mock(FacultyTeachingAssignmentRepository.class);
    private final FacultyAvailabilityRepository facultyAvailabilityRepository = mock(FacultyAvailabilityRepository.class);
    private final FacultyRepository facultyRepository = mock(FacultyRepository.class);
    private final RoomRepository roomRepository = mock(RoomRepository.class);
    private final TimeSlotRepository timeSlotRepository = mock(TimeSlotRepository.class);
    private final TimetableRepository timetableRepository = mock(TimetableRepository.class);
    private final TimetableEntryRepository timetableEntryRepository = mock(TimetableEntryRepository.class);
    private final TimetableVersioningService timetableVersioningService = mock(TimetableVersioningService.class);
    private final DraftAssignmentRepository draftAssignmentRepository = mock(DraftAssignmentRepository.class);
    private final SemesterRepository semesterRepository = mock(SemesterRepository.class);
    private final FacilityBlackoutService facilityBlackoutService = mock(FacilityBlackoutService.class);
    private final SchedulingConstraintService constraintService = mock(SchedulingConstraintService.class);

    private TimetableSolverService solverService;

    @BeforeEach
    void setUp() {
        solverService = new TimetableSolverService(
                sectionRepository,
                sectionSubjectRepository,
                facultySubjectRepository,
                facultyTeachingAssignmentRepository,
                facultyAvailabilityRepository,
                facultyRepository,
                roomRepository,
                timeSlotRepository,
                timetableRepository,
                timetableEntryRepository,
                timetableVersioningService,
                draftAssignmentRepository,
                semesterRepository,
                facilityBlackoutService,
                constraintService);

        SchedulingConstraintConfig config = new SchedulingConstraintConfig();
        config.setMinimumTravelMinutes(0);
        config.setMaxConsecutiveTeachingHours(3);
        when(constraintService.getCurrent()).thenReturn(config);
        when(facultyAvailabilityRepository.findAll()).thenReturn(List.of());
        when(draftAssignmentRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void partiallyPlacesRequirementsWhenResourcesCannotCoverEveryUnit() {
        Semester semester = mock(Semester.class);
        when(semester.getId()).thenReturn(1L);
        when(semester.getSemesterNumber()).thenReturn(1);
        when(semesterRepository.findById(1L)).thenReturn(Optional.of(semester));

        Section firstSection = section(11L, "A");
        Section secondSection = section(12L, "B");
        when(sectionRepository.findAllById(List.of(11L, 12L))).thenReturn(List.of(firstSection, secondSection));

        Subject subject = mock(Subject.class);
        when(subject.getId()).thenReturn(21L);
        when(subject.getCode()).thenReturn("CS101");
        when(subject.getSubjectType()).thenReturn(SubjectType.THEORY);
        when(subject.getSessionDurationPeriods()).thenReturn(1);
        SectionSubject firstRequirement = requirement(51L, firstSection, subject);
        SectionSubject secondRequirement = requirement(52L, secondSection, subject);
        when(sectionSubjectRepository.findBySectionIdIn(List.of(11L, 12L)))
                .thenReturn(List.of(firstRequirement, secondRequirement));

        Faculty faculty = mock(Faculty.class);
        when(faculty.getId()).thenReturn(31L);
        when(faculty.getStatus()).thenReturn(FacultyStatus.ACTIVE);
        when(faculty.getMaxWeeklyHours()).thenReturn(16);
        Faculty scopedFaculty = mock(Faculty.class);
        when(scopedFaculty.getId()).thenReturn(32L);
        when(scopedFaculty.getStatus()).thenReturn(FacultyStatus.ACTIVE);
        when(scopedFaculty.getMaxWeeklyHours()).thenReturn(16);
        when(facultyRepository.findAll()).thenReturn(List.of(faculty, scopedFaculty));
        FacultySubject eligibility = mock(FacultySubject.class);
        when(eligibility.getFaculty()).thenReturn(faculty);
        when(facultySubjectRepository.findBySubjectId(21L)).thenReturn(List.of(eligibility));
        FacultyTeachingAssignment scopedEligibility = mock(FacultyTeachingAssignment.class);
        when(scopedEligibility.getFaculty()).thenReturn(scopedFaculty);
        when(facultyTeachingAssignmentRepository.findBySectionSubjectId(51L))
                .thenReturn(List.of(scopedEligibility));
        when(facultyTeachingAssignmentRepository.findBySectionSubjectId(52L)).thenReturn(List.of());

        Room room = mock(Room.class);
        when(room.getId()).thenReturn(41L);
        when(room.getCapacity()).thenReturn(40);
        when(room.getLab()).thenReturn(false);
        when(room.getStatus()).thenReturn(RoomStatus.ACTIVE);
        Room secondRoom = mock(Room.class);
        when(secondRoom.getId()).thenReturn(42L);
        when(secondRoom.getCapacity()).thenReturn(40);
        when(secondRoom.getLab()).thenReturn(false);
        when(secondRoom.getStatus()).thenReturn(RoomStatus.ACTIVE);
        when(roomRepository.findAll()).thenReturn(List.of(room, secondRoom));

        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek("MONDAY");
        slot.setPeriodNumber(1);
        slot.setStartTime("08:00");
        slot.setEndTime("09:00");
        when(timeSlotRepository.findAll()).thenReturn(List.of(slot));
        when(facilityBlackoutService.getApplicable(1L)).thenReturn(List.of());

        GenerateTimetableRequest request = new GenerateTimetableRequest();
        request.setSemesterId(1L);
        request.setAcademicYear("2026");
        request.setSectionIds(List.of(11L, 12L));

        TimetableSolverService.DraftSolveResult result = solverService.generateDraft(request, new ScheduleDraft());

        assertNull(result.failureDetails());
        assertEquals(2, result.requiredRequirements());
        assertEquals(2, result.assignments().size());
        Map<Long, Long> facultyByRequirement = result.assignments().stream().collect(
                java.util.stream.Collectors.toMap(
                        assignment -> assignment.getRequirement().getId(),
                        assignment -> assignment.getFaculty().getId()));
        assertEquals(Map.of(51L, 32L, 52L, 31L), facultyByRequirement);
        assertTrue(result.solverStatus().equals("OPTIMAL") || result.solverStatus().equals("FEASIBLE"));
        verify(timetableRepository, never()).save(any());
        verify(timetableEntryRepository, never()).saveAll(anyList());
    }

    @Test
    void treatsPublishedFacultyAndRoomAssignmentsOutsideScopeAsFixed() {
        Semester semester = mock(Semester.class);
        when(semester.getId()).thenReturn(1L);
        when(semester.getSemesterNumber()).thenReturn(1);
        when(semesterRepository.findById(1L)).thenReturn(Optional.of(semester));
        Section section = section(11L, "A");
        when(sectionRepository.findAllById(List.of(11L))).thenReturn(List.of(section));

        Subject subject = mock(Subject.class);
        when(subject.getId()).thenReturn(21L);
        when(subject.getCode()).thenReturn("CS101");
        when(subject.getSubjectType()).thenReturn(SubjectType.THEORY);
        when(subject.getSessionDurationPeriods()).thenReturn(1);
        SectionSubject requirement = requirement(51L, section, subject);
        when(sectionSubjectRepository.findBySectionIdIn(List.of(11L))).thenReturn(List.of(requirement));

        Faculty faculty = mock(Faculty.class);
        when(faculty.getId()).thenReturn(31L);
        when(faculty.getStatus()).thenReturn(FacultyStatus.ACTIVE);
        when(faculty.getMaxWeeklyHours()).thenReturn(16);
        when(facultyRepository.findAll()).thenReturn(List.of(faculty));
        FacultySubject eligibility = mock(FacultySubject.class);
        when(eligibility.getFaculty()).thenReturn(faculty);
        when(facultySubjectRepository.findBySubjectId(21L)).thenReturn(List.of(eligibility));

        Room room = mock(Room.class);
        when(room.getId()).thenReturn(41L);
        when(room.getCapacity()).thenReturn(40);
        when(room.getLab()).thenReturn(false);
        when(room.getStatus()).thenReturn(RoomStatus.ACTIVE);
        Room alternateRoom = mock(Room.class);
        when(alternateRoom.getId()).thenReturn(42L);
        when(alternateRoom.getCapacity()).thenReturn(40);
        when(alternateRoom.getLab()).thenReturn(false);
        when(alternateRoom.getStatus()).thenReturn(RoomStatus.ACTIVE);
        when(roomRepository.findAll()).thenReturn(List.of(room, alternateRoom));

        TimeSlot firstSlot = slot(1, "08:00", "09:00");
        TimeSlot secondSlot = slot(2, "09:00", "10:00");
        when(timeSlotRepository.findAll()).thenReturn(List.of(firstSlot, secondSlot));
        when(facilityBlackoutService.getApplicable(1L)).thenReturn(List.of());

        Section committedSection = section(99L, "B");
        TimetableEntry commitment = mock(TimetableEntry.class);
        when(commitment.getSection()).thenReturn(committedSection);
        when(commitment.getFaculty()).thenReturn(faculty);
        when(commitment.getRoom()).thenReturn(room);
        when(commitment.getTimeSlot()).thenReturn(firstSlot);
        when(commitment.getDurationPeriods()).thenReturn(1);
        when(timetableEntryRepository.findActivePublishedEntriesByAcademicYear(
                "2026", TimetableStatus.PUBLISHED)).thenReturn(List.of(commitment));

        GenerateTimetableRequest request = new GenerateTimetableRequest();
        request.setSemesterId(1L);
        request.setAcademicYear("2026");
        request.setSectionIds(List.of(11L));

        TimetableSolverService.DraftSolveResult result =
                solverService.generateDraft(request, new ScheduleDraft());

        assertNull(result.failureDetails());
        assertEquals(1, result.assignments().size());
        assertEquals(2, result.assignments().get(0).getTimeSlot().getPeriodNumber());
    }

    private static Section section(Long id, String name) {
        Section section = mock(Section.class);
        Semester semester = mock(Semester.class);
        when(semester.getId()).thenReturn(1L);
        when(section.getId()).thenReturn(id);
        when(section.getName()).thenReturn(name);
        when(section.getSemester()).thenReturn(semester);
        when(section.getStudentCount()).thenReturn(25);
        return section;
    }

    private static TimeSlot slot(int period, String start, String end) {
        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek("MONDAY");
        slot.setPeriodNumber(period);
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slot;
    }

    private static SectionSubject requirement(Long id, Section section, Subject subject) {
        SectionSubject requirement = mock(SectionSubject.class);
        when(requirement.getId()).thenReturn(id);
        when(requirement.getSection()).thenReturn(section);
        when(requirement.getSubject()).thenReturn(subject);
        when(requirement.getWeeklyPeriods()).thenReturn(1);
        return requirement;
    }
}
