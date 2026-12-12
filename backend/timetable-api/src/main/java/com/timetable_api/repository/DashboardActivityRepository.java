package com.timetable_api.repository;

import com.timetable_api.entity.DashboardActivity;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DashboardActivityRepository extends JpaRepository<DashboardActivity, Long> {
    @Query("""
            select activity from DashboardActivity activity
            where (:module is null or lower(activity.module) = lower(:module))
              and (:fromTime is null or activity.createdAt >= :fromTime)
              and (:toTime is null or activity.createdAt <= :toTime)
            """)
    Page<DashboardActivity> search(
            @Param("module") String module,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            Pageable pageable);
}
