package com.timetable_api.repository;

import com.timetable_api.entity.ScheduleOperation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleOperationRepository extends JpaRepository<ScheduleOperation, Long> {
    Optional<ScheduleOperation> findFirstByDraftIdAndUndoneFalseOrderByIdDesc(Long draftId);
    List<ScheduleOperation> findByDraftIdOrderByIdDesc(Long draftId);
}
