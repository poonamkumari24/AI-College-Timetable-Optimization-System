package com.timetable_api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timetable_api.dto.request.ScheduleDraftRequest;
import com.timetable_api.dto.response.ScheduleDraftResponse;
import com.timetable_api.dto.response.ScheduleOptimizationRunResponse;
import com.timetable_api.dto.response.ScheduleReadinessResponse;
import com.timetable_api.entity.ScheduleDraftStatus;
import com.timetable_api.entity.ScheduleRunStatus;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScheduleGenerationServiceTest {
    private final ScheduleDraftService scheduleDraftService = mock(ScheduleDraftService.class);
    private final ScheduleGenerationWorker generationWorker = mock(ScheduleGenerationWorker.class);
    private ScheduleGenerationService scheduleGenerationService;

    @BeforeEach
    void setUp() {
        scheduleGenerationService = new ScheduleGenerationService(scheduleDraftService, generationWorker);
    }

    @Test
    void doesNotCreateDraftOrStartSolverWhenReadinessBlocksGeneration() {
        ScheduleDraftRequest request = request();
        ScheduleReadinessResponse readiness = new ScheduleReadinessResponse(
                false, 1L, List.of(11L), 0, 0, 0, List.of(), List.of());
        when(scheduleDraftService.checkReadiness(any())).thenReturn(readiness);

        var response = scheduleGenerationService.generate(request);

        assertEquals(readiness, response.readiness());
        assertNull(response.draft());
        assertNull(response.run());
        verify(scheduleDraftService, never()).createDraft(any());
        verify(generationWorker, never()).run(any(), any());
    }

    @Test
    void returnsDraftAndRunningRunAfterStartingReadyGeneration() {
        ScheduleDraftRequest request = request();
        ScheduleReadinessResponse readiness = new ScheduleReadinessResponse(
                true, 1L, List.of(11L), 4, 4, 25, List.of(), List.of());
        ScheduleDraftResponse draft = new ScheduleDraftResponse(
                44L, "Draft", null, 1L, "Semester 1", "2026", List.of(11L),
                ScheduleDraftStatus.DRAFT, 1L, null, null, null);
        ScheduleOptimizationRunResponse run = new ScheduleOptimizationRunResponse(
                55L, 44L, ScheduleRunStatus.RUNNING, "OR-Tools CP-SAT", null,
                null, null, null, null, null, null, null, null, null, null);
        when(scheduleDraftService.checkReadiness(any())).thenReturn(readiness);
        when(scheduleDraftService.createDraft(request)).thenReturn(draft);
        when(scheduleDraftService.startFreshOptimization(44L)).thenReturn(run);

        var response = scheduleGenerationService.generate(request);

        assertEquals(readiness, response.readiness());
        assertEquals(draft, response.draft());
        assertEquals(run, response.run());
        verify(generationWorker).run(44L, 55L);
    }

    @Test
    void marksRunFailedWhenGenerationCannotBeQueued() {
        ScheduleDraftRequest request = request();
        ScheduleReadinessResponse readiness = new ScheduleReadinessResponse(
                true, 1L, List.of(11L), 4, 4, 25, List.of(), List.of());
        ScheduleDraftResponse draft = new ScheduleDraftResponse(
                44L, "Draft", null, 1L, "Semester 1", "2026", List.of(11L),
                ScheduleDraftStatus.DRAFT, 1L, null, null, null);
        ScheduleOptimizationRunResponse run = new ScheduleOptimizationRunResponse(
                55L, 44L, ScheduleRunStatus.RUNNING, "OR-Tools CP-SAT", null,
                null, null, null, null, null, null, null, null, null, null);
        when(scheduleDraftService.checkReadiness(any())).thenReturn(readiness);
        when(scheduleDraftService.createDraft(request)).thenReturn(draft);
        when(scheduleDraftService.startFreshOptimization(44L)).thenReturn(run);
        doThrow(new IllegalStateException("executor is saturated"))
                .when(generationWorker).run(44L, 55L);

        assertThrows(IllegalStateException.class, () -> scheduleGenerationService.generate(request));

        verify(scheduleDraftService).failFreshOptimization(
                eq(44L), eq(55L), contains("executor is saturated"));
    }

    private static ScheduleDraftRequest request() {
        return new ScheduleDraftRequest(1L, "2026", List.of(11L), "Draft", null);
    }
}
