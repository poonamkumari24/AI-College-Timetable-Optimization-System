package com.timetable_api.controller;

import com.timetable_api.dto.request.GenerateTimetableRequest;
import com.timetable_api.dto.request.TimetableRequest;
import com.timetable_api.dto.response.GenerateTimetableResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.dto.response.TimetableResponse;
import com.timetable_api.dto.response.TimetableSummaryResponse;
import com.timetable_api.dto.response.TimetableValidationResponse;
import com.timetable_api.service.TimetableService;
import com.timetable_api.service.TimetableSolverService;

import jakarta.validation.Valid;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/timetables")
@CrossOrigin(origins = "http://localhost:5173")
public class TimetableController {

    private final TimetableService timetableService;
    private final TimetableSolverService timetableSolverService;

    public TimetableController(TimetableService timetableService,
                               TimetableSolverService timetableSolverService) {
        this.timetableService = timetableService;
        this.timetableSolverService = timetableSolverService;
    }

    @PostMapping("/generate")
    public ResponseEntity<GenerateTimetableResponse> generate(
            @Valid @RequestBody GenerateTimetableRequest request) {
        return ResponseEntity.ok(timetableSolverService.generate(request));
    }

    @GetMapping
    public ResponseEntity<List<TimetableResponse>> getAllTimetables() {
        return ResponseEntity.ok(timetableService.getAllTimetables());
    }

    @GetMapping("/published")
    public ResponseEntity<List<TimetableResponse>> getPublishedTimetables(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) String academicYear) {
        return ResponseEntity.ok(timetableService.getPublishedTimetables(
                semesterId, programId, departmentId, sectionId, academicYear));
    }

    @GetMapping("/latest")
    public ResponseEntity<TimetableResponse> getLatestPublishedTimetable(
            @RequestParam(required = false) Long semesterId) {
        return ResponseEntity.ok(timetableService.getLatestPublishedTimetable(semesterId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TimetableResponse> getTimetableById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(timetableService.getTimetableById(id));
    }

    @GetMapping("/{id}/entries")
    public ResponseEntity<List<TimetableEntryResponse>> getEntries(
            @PathVariable Long id,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) Long roomId) {
        return ResponseEntity.ok(timetableService.getEntries(id, sectionId, facultyId, roomId));
    }

    @GetMapping("/{id}/versions")
    public ResponseEntity<List<TimetableResponse>> getVersions(@PathVariable Long id) {
        return ResponseEntity.ok(timetableService.getVersions(id));
    }

    @GetMapping("/{id}/validate")
    public ResponseEntity<TimetableValidationResponse> validate(
            @PathVariable Long id) {
        return ResponseEntity.ok(timetableService.validate(id));
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<TimetableSummaryResponse> getSummary(
            @PathVariable Long id) {
        return ResponseEntity.ok(timetableService.getSummary(id));
    }

    @GetMapping("/{id}/export.csv")
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long id) {
        byte[] content = timetableService.exportCsv(id).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("timetable-" + id + ".csv").build().toString())
                .body(content);
    }

    @PostMapping
    public ResponseEntity<TimetableResponse> createTimetable(
           @Valid @RequestBody TimetableRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(timetableService.createTimetable(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TimetableResponse> updateTimetable(
            @PathVariable Long id,
            @Valid @RequestBody TimetableRequest request
    ) {
        return ResponseEntity.ok(
                timetableService.updateTimetable(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTimetable(@PathVariable Long id) {
        timetableService.deleteTimetable(id);
        return ResponseEntity.noContent().build();
    }
}