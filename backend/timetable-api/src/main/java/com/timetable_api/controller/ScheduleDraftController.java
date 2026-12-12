package com.timetable_api.controller;

import com.timetable_api.dto.request.DraftAssignmentRequest;
import com.timetable_api.dto.request.ScheduleReadinessRequest;
import com.timetable_api.dto.request.ScheduleDraftRequest;
import com.timetable_api.dto.response.*;
import com.timetable_api.service.ScheduleGenerationService;
import com.timetable_api.service.ScheduleDraftService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scheduling")
@CrossOrigin(origins = "http://localhost:5173")
public class ScheduleDraftController {
    private final ScheduleDraftService scheduleDraftService;
    private final ScheduleGenerationService scheduleGenerationService;

    public ScheduleDraftController(
            ScheduleDraftService scheduleDraftService,
            ScheduleGenerationService scheduleGenerationService) {
        this.scheduleDraftService = scheduleDraftService;
        this.scheduleGenerationService = scheduleGenerationService;
    }

    @GetMapping("/drafts")
    public List<ScheduleDraftResponse> listDrafts(@RequestParam(required = false) Long semesterId) {
        return scheduleDraftService.listDrafts(semesterId);
    }

    @PostMapping("/drafts")
    public ScheduleDraftResponse createDraft(@Valid @RequestBody ScheduleDraftRequest request) {
        return scheduleDraftService.createDraft(request);
    }

    @PostMapping("/readiness")
    public ScheduleReadinessResponse checkReadiness(
            @Valid @RequestBody ScheduleReadinessRequest request) {
        return scheduleDraftService.checkReadiness(request);
    }

    @PostMapping("/generate")
    public ScheduleGenerationResponse generate(@Valid @RequestBody ScheduleDraftRequest request) {
        return scheduleGenerationService.generate(request);
    }

    @PostMapping("/drafts/from-timetable/{timetableId}")
    public ScheduleDraftResponse createRevision(@PathVariable Long timetableId) {
        return scheduleDraftService.createRevision(timetableId);
    }

    @GetMapping("/drafts/{draftId}")
    public ScheduleDraftResponse getDraft(@PathVariable Long draftId) {
        return scheduleDraftService.getDraft(draftId);
    }

    @GetMapping("/drafts/{draftId}/summary")
    public ScheduleSummaryResponse getSummary(@PathVariable Long draftId) {
        return scheduleDraftService.getSummary(draftId);
    }

    @GetMapping("/drafts/{draftId}/assignments")
    public List<DraftAssignmentResponse> getAssignments(@PathVariable Long draftId) {
        return scheduleDraftService.getAssignments(draftId);
    }

    @GetMapping("/drafts/{draftId}/unassigned")
    public List<UnassignedRequirementResponse> getUnassigned(@PathVariable Long draftId) {
        return scheduleDraftService.getUnassigned(draftId);
    }

    @PostMapping("/drafts/{draftId}/assignments")
    public DraftAssignmentResponse createAssignment(
            @PathVariable Long draftId,
            @Valid @RequestBody DraftAssignmentRequest request) {
        return scheduleDraftService.createAssignment(draftId, request);
    }

    @PutMapping("/drafts/{draftId}/assignments/{assignmentId}")
    public DraftAssignmentResponse updateAssignment(
            @PathVariable Long draftId,
            @PathVariable Long assignmentId,
            @Valid @RequestBody DraftAssignmentRequest request) {
        return scheduleDraftService.updateAssignment(draftId, assignmentId, request);
    }

    @DeleteMapping("/drafts/{draftId}/assignments/{assignmentId}")
    public ResponseEntity<Void> deleteAssignment(
            @PathVariable Long draftId, @PathVariable Long assignmentId) {
        scheduleDraftService.deleteAssignment(draftId, assignmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/drafts/{draftId}/optimize")
    public ScheduleOptimizationRunResponse optimize(@PathVariable Long draftId) {
        return scheduleDraftService.optimize(draftId);
    }

    @GetMapping("/drafts/{draftId}/runs")
    public List<ScheduleOptimizationRunResponse> getRuns(@PathVariable Long draftId) {
        return scheduleDraftService.getRuns(draftId);
    }

    @GetMapping("/runs/{runId}/logs")
    public List<ScheduleSolverLogResponse> getRunLogs(@PathVariable Long runId) {
        return scheduleDraftService.getRunLogs(runId);
    }

    @PostMapping("/drafts/{draftId}/validate")
    public ScheduleValidationResponse validate(@PathVariable Long draftId) {
        return scheduleDraftService.validate(draftId);
    }

    @PostMapping("/drafts/{draftId}/publish")
    public ScheduleDraftResponse publish(@PathVariable Long draftId) {
        return scheduleDraftService.publish(draftId);
    }

    @PostMapping("/drafts/{draftId}/undo")
    public ResponseEntity<Void> undo(@PathVariable Long draftId) {
        scheduleDraftService.undo(draftId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/drafts/{draftId}/reset")
    public ResponseEntity<Void> reset(@PathVariable Long draftId) {
        scheduleDraftService.reset(draftId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/drafts/{draftId}/export.csv")
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long draftId) {
        byte[] content = scheduleDraftService.exportCsv(draftId).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("schedule-draft-" + draftId + ".csv").build()
                                .toString())
                .body(content);
    }
}
