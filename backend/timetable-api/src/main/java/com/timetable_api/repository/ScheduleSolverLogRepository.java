package com.timetable_api.repository;

import com.timetable_api.entity.ScheduleSolverLog;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleSolverLogRepository extends JpaRepository<ScheduleSolverLog, Long> {
    List<ScheduleSolverLog> findByRunIdOrderByIdDesc(Long runId, Pageable pageable);
}
