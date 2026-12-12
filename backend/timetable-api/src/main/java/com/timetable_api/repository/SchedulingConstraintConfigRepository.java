package com.timetable_api.repository;

import com.timetable_api.entity.SchedulingConstraintConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchedulingConstraintConfigRepository extends JpaRepository<SchedulingConstraintConfig, Long> {
    Optional<SchedulingConstraintConfig> findFirstByOrderByIdAsc();
}
