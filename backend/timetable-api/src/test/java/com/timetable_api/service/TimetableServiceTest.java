package com.timetable_api.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TimetableServiceTest {
    private final TimetableRepository timetableRepository = mock(TimetableRepository.class);
    private final TimetableService service = new TimetableService(
            timetableRepository,
            mock(TimetableEntryRepository.class),
            mock(TimeSlotRepository.class));

    @Test
    void publishedTimetablesCannotBeDeleted() {
        Timetable published = new Timetable();
        published.setStatus(TimetableStatus.PUBLISHED);
        when(timetableRepository.findById(15L)).thenReturn(Optional.of(published));

        assertThrows(IllegalArgumentException.class, () -> service.deleteTimetable(15L));
        verify(timetableRepository, never()).delete(published);
    }
}
