package com.timetable_api.repository;

import com.timetable_api.entity.DraftAssignment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DraftAssignmentRepository extends JpaRepository<DraftAssignment, Long> {
    List<DraftAssignment> findByDraftIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(Long draftId);
    List<DraftAssignment> findByDraftId(Long draftId);
    Optional<DraftAssignment> findByIdAndDraftId(Long id, Long draftId);
    Optional<DraftAssignment> findByDraftIdAndRequirementIdAndUnitIndex(
            Long draftId, Long requirementId, Integer unitIndex);
    boolean existsByDraftIdAndRequirementIdAndUnitIndex(Long draftId, Long requirementId, Integer unitIndex);
}
