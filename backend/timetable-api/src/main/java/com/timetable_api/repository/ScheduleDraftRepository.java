package com.timetable_api.repository;

import com.timetable_api.entity.ScheduleDraft;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleDraftRepository extends JpaRepository<ScheduleDraft, Long> {
    List<ScheduleDraft> findBySemesterIdOrderByUpdatedAtDesc(Long semesterId);
}
