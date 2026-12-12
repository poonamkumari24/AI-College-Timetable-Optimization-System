package com.timetable_api.repository;

import com.timetable_api.entity.FacilityBlackout;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacilityBlackoutRepository extends JpaRepository<FacilityBlackout, Long> {
    List<FacilityBlackout> findByRoomIdOrderByStartDateAscStartTimeAsc(Long roomId);
    List<FacilityBlackout> findBySemesterId(Long semesterId);
    List<FacilityBlackout> findByRoomIdAndActiveTrue(Long roomId);
}
