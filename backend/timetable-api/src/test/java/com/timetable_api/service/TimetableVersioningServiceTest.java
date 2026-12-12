package com.timetable_api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.timetable_api.entity.Section;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.repository.TimetableRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TimetableVersioningServiceTest {
    private final TimetableRepository timetableRepository = mock(TimetableRepository.class);
    private final TimetableVersioningService service = new TimetableVersioningService(timetableRepository);

    @Test
    void firstPublicationStartsAtVersionOne() {
        Timetable candidate = candidate();
        when(timetableRepository
                .findByScopeKeyAndAcademicTermIdAndAcademicYearOrderByVersionNumberDesc(
                        anyString(), eq(7L), eq("2026-2027")))
                .thenReturn(List.of());

        service.preparePublication(candidate);

        assertEquals(1, candidate.getVersionNumber());
        assertEquals(TimetableStatus.PUBLISHED, candidate.getStatus());
        assertEquals(64, candidate.getScopeKey().length());
        assertNotNull(candidate.getPublishedAt());
        assertNull(candidate.getPreviousVersion());
    }

    @Test
    void laterPublicationSupersedesAndLinksTheCurrentVersion() {
        Timetable previous = new Timetable();
        previous.setStatus(TimetableStatus.PUBLISHED);
        previous.setVersionNumber(4);
        Timetable candidate = candidate();
        when(timetableRepository
                .findByScopeKeyAndAcademicTermIdAndAcademicYearOrderByVersionNumberDesc(
                        anyString(), eq(7L), eq("2026-2027")))
                .thenReturn(List.of(previous));

        service.preparePublication(candidate);

        assertEquals(TimetableStatus.SUPERSEDED, previous.getStatus());
        assertEquals(5, candidate.getVersionNumber());
        assertEquals(previous, candidate.getPreviousVersion());
        assertEquals(TimetableStatus.PUBLISHED, candidate.getStatus());
    }

    private static Timetable candidate() {
        Semester semester = mock(Semester.class);
        when(semester.getId()).thenReturn(7L);
        Section section = mock(Section.class);
        when(section.getId()).thenReturn(11L);
        Timetable timetable = new Timetable();
        timetable.setAcademicTerm(semester);
        timetable.setAcademicYear("2026-2027");
        timetable.setSections(new LinkedHashSet<>(List.of(section)));
        return timetable;
    }
}
