package com.timetable_api.repository;

import com.timetable_api.entity.RoomEquipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomEquipmentRepository extends JpaRepository<RoomEquipment, Long> {
    List<RoomEquipment> findByRoomIdOrderByIdAsc(Long roomId);
    Optional<RoomEquipment> findByIdAndRoomId(Long id, Long roomId);
    long countByStatus(com.timetable_api.entity.EquipmentStatus status);
    void deleteByRoomId(Long roomId);
}
