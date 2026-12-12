package com.timetable_api.controller;

import com.timetable_api.dto.request.FacultyAvailabilityRequest;
import com.timetable_api.dto.response.FacultyAvailabilityResponse;
import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.service.FacultyAvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class FacultyAvailabilityController {
    private final FacultyAvailabilityService availabilityService;

    public FacultyAvailabilityController(FacultyAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/api/faculty-availability")
    public List<FacultyAvailabilityResponse> getAll() {
        return availabilityService.getAll().stream()
                .map(FacultyAvailabilityController::toResponse).toList();
    }

    @GetMapping("/api/faculty/{facultyId}/availability")
    public List<FacultyAvailabilityResponse> getByFaculty(@PathVariable Long facultyId) {
        return availabilityService.getByFaculty(facultyId).stream()
                .map(FacultyAvailabilityController::toResponse).toList();
    }

    @PostMapping("/api/faculty/{facultyId}/availability")
    public ResponseEntity<FacultyAvailabilityResponse> create(
            @PathVariable Long facultyId,
            @Valid @RequestBody FacultyAvailabilityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(availabilityService.create(facultyId, request)));
    }

    @PutMapping("/api/faculty-availability/{id}")
    public FacultyAvailabilityResponse update(
            @PathVariable Long id,
            @Valid @RequestBody FacultyAvailabilityRequest request) {
        return toResponse(availabilityService.update(id, request));
    }

    @DeleteMapping("/api/faculty-availability/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        availabilityService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static FacultyAvailabilityResponse toResponse(FacultyAvailability availability) {
        return new FacultyAvailabilityResponse(
                availability.getId(),
                availability.getFaculty().getId(),
                availability.getSemester() == null ? null : availability.getSemester().getId(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getAvailabilityType(),
                availability.getNote(),
                availability.getConstraintPriority(),
                availability.isHardConstraint(),
                availability.getEffectiveStartDate(),
                availability.getEffectiveEndDate(),
                availability.getCreatedAt(),
                availability.getUpdatedAt());
    }
}
