package com.timetable_api.controller;

import com.timetable_api.entity.Faculty;
import com.timetable_api.service.FacultyService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;

import com.timetable_api.dto.request.FacultyRequest;
import com.timetable_api.dto.request.FacultyStatusRequest;
import com.timetable_api.dto.response.FacultyResponse;
import com.timetable_api.mapper.FacultyMapper;
import com.timetable_api.entity.FacultyStatus;

@RestController
@RequestMapping("/api/faculty")
@CrossOrigin(origins = "http://localhost:5173")
public class FacultyController {

    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    @GetMapping
    public ResponseEntity<List<FacultyResponse>> getAllFaculty(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String designation,
            @RequestParam(required = false) FacultyStatus status) {
        List<FacultyResponse> response =
                facultyService.getAllFaculty(search, departmentId, designation, status)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/department/{departmentId}")
    public ResponseEntity<List<FacultyResponse>> getFacultyByDepartment(
            @PathVariable Long departmentId) {
        return ResponseEntity.ok(facultyService.getAllFaculty(null, departmentId, null, null)
                .stream().map(this::toResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FacultyResponse> getFacultyById(
            @PathVariable Long id) {
        Faculty faculty = facultyService.getFacultyById(id);
        return ResponseEntity.ok(toResponse(faculty));
    }

    @PostMapping
    public ResponseEntity<FacultyResponse> createFaculty(
            @Valid @RequestBody FacultyRequest request) {
        Faculty createdFaculty = facultyService.createFaculty(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(createdFaculty));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FacultyResponse> updateFaculty(
            @PathVariable Long id,
            @Valid @RequestBody FacultyRequest request) {
        Faculty updatedFaculty =
                facultyService.updateFaculty(id, request);

        return ResponseEntity.ok(toResponse(updatedFaculty));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<FacultyResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody FacultyStatusRequest request) {
        return ResponseEntity.ok(toResponse(facultyService.updateStatus(id, request.getStatus())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFaculty(@PathVariable Long id) {
        facultyService.deleteFaculty(id);
        return ResponseEntity.noContent().build();
    }

    private FacultyResponse toResponse(Faculty faculty) {
        FacultyResponse response = FacultyMapper.toResponse(faculty);
        response.setWeeklyScheduledHours(facultyService.getWeeklyScheduledHours(faculty.getId()));
        return response;
    }
}