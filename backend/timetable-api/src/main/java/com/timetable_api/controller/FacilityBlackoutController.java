package com.timetable_api.controller;

import com.timetable_api.dto.request.FacilityBlackoutRequest;
import com.timetable_api.dto.response.AvailabilityConflictResponse;
import com.timetable_api.dto.response.FacilityBlackoutCheckResponse;
import com.timetable_api.dto.response.FacilityBlackoutResponse;
import com.timetable_api.entity.FacilityBlackout;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.service.FacilityBlackoutService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/availability/blackouts")
@CrossOrigin(origins = "http://localhost:5173")
public class FacilityBlackoutController {
    private final FacilityBlackoutService blackoutService;

    public FacilityBlackoutController(FacilityBlackoutService blackoutService) {
        this.blackoutService = blackoutService;
    }

    @GetMapping
    public List<FacilityBlackoutResponse> getAll(
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String dayOfWeek) {
        return blackoutService.getAll(roomId, semesterId, building, date, dayOfWeek).stream()
                .map(FacilityBlackoutController::toResponse).toList();
    }

    @GetMapping("/facility/{roomId}")
    public List<FacilityBlackoutResponse> getForFacility(
            @PathVariable Long roomId,
            @RequestParam(required = false) Long semesterId) {
        return blackoutService.getAll(roomId, semesterId, null, null, null).stream()
                .map(FacilityBlackoutController::toResponse).toList();
    }

    @GetMapping("/check")
    public FacilityBlackoutCheckResponse check(
            @RequestParam Long roomId,
            @RequestParam String dayOfWeek,
            @RequestParam LocalTime startTime,
            @RequestParam LocalTime endTime,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long excludeId) {
        List<AvailabilityConflictResponse> conflicts =
                blackoutService.checkConflicts(roomId, semesterId, dayOfWeek, startTime, endTime, excludeId);
        return new FacilityBlackoutCheckResponse(!conflicts.isEmpty(), conflicts);
    }

    @GetMapping("/{id}")
    public FacilityBlackoutResponse getById(@PathVariable Long id) {
        return toResponse(blackoutService.getById(id));
    }

    @PostMapping
    public ResponseEntity<FacilityBlackoutResponse> create(@Valid @RequestBody FacilityBlackoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(blackoutService.create(request)));
    }

    @PutMapping("/{id}")
    public FacilityBlackoutResponse update(
            @PathVariable Long id, @Valid @RequestBody FacilityBlackoutRequest request) {
        return toResponse(blackoutService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        blackoutService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static FacilityBlackoutResponse toResponse(FacilityBlackout blackout) {
        return new FacilityBlackoutResponse(
                blackout.getId(), blackout.getRoom().getId(), blackout.getRoom().getName(),
                blackout.getRoom().getCode(), blackout.getRoom().getBuilding(),
                blackout.getSemester() == null ? null : blackout.getSemester().getId(),
                blackout.getBlackoutType(), blackout.getStartDate(), blackout.getEndDate(),
                blackout.getDayOfWeek(), blackout.getStartTime(), blackout.getEndTime(),
                blackout.isRecurringWeekly(), blackout.isActive(), blackout.getReason(),
                blackout.getMaintenanceDetails(), blackout.getCreatedAt(), blackout.getUpdatedAt());
    }
}
