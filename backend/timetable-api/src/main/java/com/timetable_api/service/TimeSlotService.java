package com.timetable_api.service;

import com.timetable_api.entity.TimeSlot;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.TimeSlotRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import com.timetable_api.dto.request.TimeSlotRequest;
import com.timetable_api.dto.response.TimeSlotResponse;
import com.timetable_api.mapper.TimeSlotMapper;

@Service
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;

    public TimeSlotService(TimeSlotRepository timeSlotRepository) {
        this.timeSlotRepository = timeSlotRepository;
    }

    public List<TimeSlotResponse> getAllTimeSlots() {
        return timeSlotRepository.findAll()
                .stream()
                .map(TimeSlotMapper::toResponse)
                .toList();
    }

    public TimeSlotResponse getTimeSlotById(Long id) {
        TimeSlot timeSlot = timeSlotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
        "Time slot not found with id: " + id));

        return TimeSlotMapper.toResponse(timeSlot);
    }

    public TimeSlotResponse createTimeSlot(TimeSlotRequest request) {
        validateRequest(request, null);
        TimeSlot timeSlot = new TimeSlot();

        timeSlot.setDayOfWeek(request.getDayOfWeek().trim().toUpperCase(Locale.ROOT));
        timeSlot.setPeriodNumber(request.getPeriodNumber());
        timeSlot.setStartTime(normalizeTime(request.getStartTime()).toString());
        timeSlot.setEndTime(normalizeTime(request.getEndTime()).toString());

        TimeSlot savedTimeSlot = timeSlotRepository.save(timeSlot);

        return TimeSlotMapper.toResponse(savedTimeSlot);
    }

    public TimeSlotResponse updateTimeSlot(
            Long id,
            TimeSlotRequest request
    ) {
        TimeSlot timeSlot = timeSlotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
        "Time slot not found with id: " + id));

        validateRequest(request, id);
        timeSlot.setDayOfWeek(request.getDayOfWeek().trim().toUpperCase(Locale.ROOT));
        timeSlot.setPeriodNumber(request.getPeriodNumber());
        timeSlot.setStartTime(normalizeTime(request.getStartTime()).toString());
        timeSlot.setEndTime(normalizeTime(request.getEndTime()).toString());

        TimeSlot updatedTimeSlot = timeSlotRepository.save(timeSlot);

        return TimeSlotMapper.toResponse(updatedTimeSlot);
    }

    public void deleteTimeSlot(Long id) {
        TimeSlot timeSlot = timeSlotRepository.findById(id)
               .orElseThrow(() -> new ResourceNotFoundException(
        "Time slot not found with id: " + id));

        timeSlotRepository.delete(timeSlot);
    }

    private void validateRequest(TimeSlotRequest request, Long excludedId) {
        String day;
        try {
            day = DayOfWeek.valueOf(request.getDayOfWeek().trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Day of week must be a valid day name.", exception);
        }
        LocalTime start = normalizeTime(request.getStartTime());
        LocalTime end = normalizeTime(request.getEndTime());
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Time slot end time must be later than its start time.");
        }
        for (TimeSlot existing : timeSlotRepository.findAll()) {
            if (!existing.getDayOfWeek().equalsIgnoreCase(day)
                    || excludedId != null && excludedId.equals(existing.getId())) {
                continue;
            }
            if (existing.getPeriodNumber().equals(request.getPeriodNumber())) {
                throw new IllegalArgumentException(
                        "A time slot already exists for " + day + " period " + request.getPeriodNumber() + ".");
            }
            LocalTime existingStart = normalizeTime(existing.getStartTime());
            LocalTime existingEnd = normalizeTime(existing.getEndTime());
            if (start.isBefore(existingEnd) && existingStart.isBefore(end)) {
                throw new IllegalArgumentException("Time slots on the same day cannot overlap.");
            }
            if ((existing.getPeriodNumber() < request.getPeriodNumber() && !existingStart.isBefore(start))
                    || (existing.getPeriodNumber() > request.getPeriodNumber() && !start.isBefore(existingStart))) {
                throw new IllegalArgumentException("Time slots must follow period-number order.");
            }
        }
    }

    private static LocalTime normalizeTime(String value) {
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            try {
                return LocalTime.parse(value.trim(), DateTimeFormatter.ofPattern("h:mm a", Locale.US));
            } catch (DateTimeParseException invalidTime) {
                throw new IllegalArgumentException("Time slots must use HH:mm or h:mm AM/PM format.", invalidTime);
            }
        }
    }
}