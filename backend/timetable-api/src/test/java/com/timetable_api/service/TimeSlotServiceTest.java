package com.timetable_api.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timetable_api.dto.request.TimeSlotRequest;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.repository.TimeSlotRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class TimeSlotServiceTest {
    private final TimeSlotRepository timeSlotRepository = mock(TimeSlotRepository.class);
    private final TimeSlotService service = new TimeSlotService(timeSlotRepository);

    @Test
    void rejectsOverlappingPeriodsOnTheSameDay() {
        when(timeSlotRepository.findAll()).thenReturn(List.of(slot(1, "09:00", "10:00")));

        assertThrows(IllegalArgumentException.class,
                () -> service.createTimeSlot(request(2, "09:30", "10:30")));

        verify(timeSlotRepository, never()).save(any(TimeSlot.class));
    }

    @Test
    void rejectsPeriodTimesThatDoNotFollowPeriodNumberOrder() {
        when(timeSlotRepository.findAll()).thenReturn(List.of(slot(1, "09:00", "10:00")));

        assertThrows(IllegalArgumentException.class,
                () -> service.createTimeSlot(request(2, "08:00", "09:00")));

        verify(timeSlotRepository, never()).save(any(TimeSlot.class));
    }

    @Test
    void rejectsEndTimeThatIsNotAfterStartTime() {
        when(timeSlotRepository.findAll()).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> service.createTimeSlot(request(1, "10:00", "10:00")));

        verify(timeSlotRepository, never()).save(any(TimeSlot.class));
    }

    private static TimeSlot slot(int period, String start, String end) {
        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek("MONDAY");
        slot.setPeriodNumber(period);
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slot;
    }

    private static TimeSlotRequest request(int period, String start, String end) {
        TimeSlotRequest request = new TimeSlotRequest();
        request.setDayOfWeek("MONDAY");
        request.setPeriodNumber(period);
        request.setStartTime(start);
        request.setEndTime(end);
        return request;
    }
}
