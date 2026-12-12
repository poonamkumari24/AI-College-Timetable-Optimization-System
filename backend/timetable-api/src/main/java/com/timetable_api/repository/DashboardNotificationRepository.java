package com.timetable_api.repository;

import com.timetable_api.entity.DashboardNotification;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DashboardNotificationRepository extends JpaRepository<DashboardNotification, Long> {
    Page<DashboardNotification> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<DashboardNotification> findByReadFalseOrderByCreatedAtDesc(Pageable pageable);
    long countByReadFalse();

    @Modifying
    @Query("update DashboardNotification notification set notification.read = true, notification.readAt = :readAt "
            + "where notification.read = false")
    int markAllUnreadAsRead(@Param("readAt") LocalDateTime readAt);
}
