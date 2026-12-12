package com.timetable_api.controller;

import com.timetable_api.dto.request.AvailabilitySubmissionActionRequest;
import com.timetable_api.dto.request.FacultyAvailabilityDraftRequest;
import com.timetable_api.dto.request.SchedulingConstraintRequest;
import com.timetable_api.dto.response.AvailabilityConflictResponse;
import com.timetable_api.dto.response.AvailabilitySubmissionResponse;
import com.timetable_api.dto.response.AvailabilitySummaryResponse;
import com.timetable_api.dto.response.FacultyAvailabilityResponse;
import com.timetable_api.dto.response.FacultyAvailabilityWeeklyResponse;
import com.timetable_api.dto.response.SchedulingConstraintResponse;
import com.timetable_api.service.AvailabilityWorkflowService;
import com.timetable_api.service.SchedulingConstraintService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/availability")
@CrossOrigin(origins = "http://localhost:5173")
public class AvailabilityController {
    private final AvailabilityWorkflowService workflowService;
    private final SchedulingConstraintService constraintService;

    public AvailabilityController(
            AvailabilityWorkflowService workflowService,
            SchedulingConstraintService constraintService) {
        this.workflowService = workflowService;
        this.constraintService = constraintService;
    }

    @GetMapping("/faculty/{facultyId}")
    public List<FacultyAvailabilityResponse> getFacultyAvailability(
            @PathVariable Long facultyId, @RequestParam(required = false) Long semesterId) {
        return workflowService.getWeekly(facultyId, semesterId).availability();
    }

    @GetMapping("/faculty/{facultyId}/weekly")
    public FacultyAvailabilityWeeklyResponse getWeekly(
            @PathVariable Long facultyId, @RequestParam(required = false) Long semesterId) {
        return workflowService.getWeekly(facultyId, semesterId);
    }

    @PostMapping("/faculty/{facultyId}/draft")
    public List<FacultyAvailabilityResponse> saveDraft(
            @PathVariable Long facultyId, @Valid @RequestBody FacultyAvailabilityDraftRequest request) {
        return workflowService.saveDraft(facultyId, request);
    }

    @PostMapping("/faculty/{facultyId}/submit")
    public AvailabilitySubmissionResponse submit(
            @PathVariable Long facultyId,
            @RequestBody AvailabilitySubmissionActionRequest request) {
        return workflowService.submit(facultyId, request);
    }

    @GetMapping("/submissions")
    public List<AvailabilitySubmissionResponse> getRoster(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search) {
        return workflowService.getRoster(semesterId, departmentId, search);
    }

    @GetMapping("/submissions/{facultyId}")
    public AvailabilitySubmissionResponse getSubmission(
            @PathVariable Long facultyId, @RequestParam(required = false) Long semesterId) {
        return workflowService.getSubmissionStatus(facultyId, semesterId);
    }

    @PutMapping("/submissions/{facultyId}/verify")
    public AvailabilitySubmissionResponse verify(
            @PathVariable Long facultyId,
            @RequestBody AvailabilitySubmissionActionRequest request) {
        return workflowService.verify(facultyId, request);
    }

    @PutMapping("/submissions/{facultyId}/exempt")
    public AvailabilitySubmissionResponse exempt(
            @PathVariable Long facultyId,
            @RequestBody AvailabilitySubmissionActionRequest request) {
        return workflowService.exempt(facultyId, request);
    }

    @GetMapping("/summary")
    public AvailabilitySummaryResponse getSummary(@RequestParam(required = false) Long semesterId) {
        return workflowService.getSummary(semesterId);
    }

    @GetMapping("/constraints")
    public SchedulingConstraintResponse getConstraints() {
        return constraintService.getResponse();
    }

    @PutMapping("/constraints")
    public SchedulingConstraintResponse updateConstraints(
            @Valid @RequestBody SchedulingConstraintRequest request) {
        return constraintService.update(request);
    }

    @PostMapping("/validate/faculty/{facultyId}")
    public List<AvailabilityConflictResponse> validateFaculty(
            @PathVariable Long facultyId, @RequestBody AvailabilitySubmissionActionRequest request) {
        return workflowService.getWeekly(facultyId, request.semesterId()).conflicts();
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> export(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "FACULTY") String mode) {
        boolean facilityMode = "BLACKOUTS".equalsIgnoreCase(mode);
        String filename = facilityMode ? "facility-blackouts.csv" : "faculty-availability.csv";
        String content = workflowService.exportCsv(semesterId, departmentId, search, facilityMode);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(content);
    }
}
