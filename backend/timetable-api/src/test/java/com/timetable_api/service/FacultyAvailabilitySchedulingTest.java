package com.timetable_api.service;

import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyAvailabilityType;
import com.timetable_api.entity.TimeSlot;
import org.junit.jupiter.api.Test;
import java.time.LocalTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FacultyAvailabilitySchedulingTest {
    @Test
    void blocksUnavailableWindowsAndAllowsSlotsOutsideThem() {
        TimeSlot morning = slot("MONDAY", 1, "09:00", "10:00");
        FacultyAvailability unavailable = window(
                "MONDAY", "09:30", "10:30", FacultyAvailabilityType.UNAVAILABLE);

        assertFalse(TimetableSolverService.isFacultyAvailable(
                morning, 1, List.of(morning), List.of(unavailable)));
    }

    @Test
    void availableWindowsOnOneDayDoNotMakeOtherDaysUnrestricted() {
        TimeSlot monday = slot("MONDAY", 1, "09:00", "10:00");
        TimeSlot tuesday = slot("TUESDAY", 1, "09:00", "10:00");
        FacultyAvailability allowedMonday = window(
                "MONDAY", "08:00", "12:00", FacultyAvailabilityType.AVAILABLE);

        assertTrue(TimetableSolverService.isFacultyAvailable(
                monday, 1, List.of(monday, tuesday), List.of(allowedMonday)));
        assertFalse(TimetableSolverService.isFacultyAvailable(
                tuesday, 1, List.of(monday, tuesday), List.of(allowedMonday)));
    }

    @Test
    void unavailableWindowOverridesAnAvailableWindow() {
        TimeSlot monday = slot("MONDAY", 1, "09:00", "10:00");
        List<FacultyAvailability> windows = List.of(
                window("MONDAY", "08:00", "12:00", FacultyAvailabilityType.AVAILABLE),
                window("MONDAY", "09:30", "10:30", FacultyAvailabilityType.UNAVAILABLE));

        assertFalse(TimetableSolverService.isFacultyAvailable(monday, 1, List.of(monday), windows));
    }

    private static TimeSlot slot(String day, int period, String start, String end) {
        TimeSlot slot = new TimeSlot();
        slot.setDayOfWeek(day);
        slot.setPeriodNumber(period);
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slot;
    }

    private static FacultyAvailability window(
            String day, String start, String end, FacultyAvailabilityType type) {
        FacultyAvailability window = new FacultyAvailability();
        window.setDayOfWeek(day);
        window.setStartTime(LocalTime.parse(start));
        window.setEndTime(LocalTime.parse(end));
        window.setAvailabilityType(type);
        return window;
    }
}
