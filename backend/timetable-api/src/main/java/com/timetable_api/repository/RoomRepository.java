package com.timetable_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.timetable_api.entity.Room;
import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    @Override
    @EntityGraph(attributePaths = "equipment")
    List<Room> findAll();

    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}