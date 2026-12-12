package com.timetable_api.mapper;

import com.timetable_api.dto.response.RoomResponse;
import com.timetable_api.dto.response.RoomEquipmentResponse;
import com.timetable_api.entity.Room;
import com.timetable_api.entity.RoomCategory;
import com.timetable_api.entity.RoomStatus;

public class RoomMapper {

    private RoomMapper() {
    }

    public static RoomResponse toResponse(Room room) {

        Long departmentId = room.getDepartment() != null
                ? room.getDepartment().getId()
                : null;

        String departmentName = room.getDepartment() != null
                ? room.getDepartment().getName()
                : null;

        String category = room.getCategory() != null
                ? room.getCategory().name()
                : Boolean.TRUE.equals(room.getLab())
                        ? RoomCategory.COMPUTER_LAB.name()
                        : RoomCategory.LECTURE_CLASSROOM.name();

        return new RoomResponse(
                room.getId(),
                room.getCode() != null ? room.getCode() : room.getName(),
                room.getName(),
                room.getCapacity(),
                room.getLab(),
                category,
                room.getBuilding() != null ? room.getBuilding() : departmentName,
                room.getFloor(),
                room.getWing(),
                room.getDescription(),
                room.getSeatingType(),
                room.getStatus() != null ? room.getStatus().name() : RoomStatus.ACTIVE.name(),
                room.getMaintenanceNote(),
                0,
                0,
                java.util.List.of(),
                departmentId,
                departmentName,
                room.getEquipment().stream()
                        .map(equipment -> new RoomEquipmentResponse(
                                equipment.getId(),
                                room.getId(),
                                equipment.getName(),
                                equipment.getEquipmentType(),
                                equipment.getStatus().name(),
                                equipment.getDiagnosticCondition(),
                                equipment.getDiagnosticNotes(),
                                equipment.getLastChecked()))
                        .toList()
        );
    }
}