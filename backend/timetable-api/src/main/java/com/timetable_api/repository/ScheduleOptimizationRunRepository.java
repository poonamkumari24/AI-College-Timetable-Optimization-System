package com.timetable_api.repository;

import com.timetable_api.entity.ScheduleOptimizationRun;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleOptimizationRunRepository extends JpaRepository<ScheduleOptimizationRun, Long> {
    List<ScheduleOptimizationRun> findByDraftIdOrderByIdDesc(Long draftId);
    List<ScheduleOptimizationRun> findTopByOrderByIdDesc();
    List<ScheduleOptimizationRun> findTopByDraft_Semester_IdOrderByIdDesc(Long semesterId);
    long countByDraft_Semester_Id(Long semesterId);
}
