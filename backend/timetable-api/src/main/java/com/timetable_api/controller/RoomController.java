package com.timetable_api.controller;

import com.timetable_api.dto.request.RoomEquipmentRequest;
import com.timetable_api.dto.request.RoomRequest;
import com.timetable_api.dto.response.FacilityConflictResponse;
import com.timetable_api.dto.response.FacilitySummaryResponse;
import com.timetable_api.dto.response.FacilityUtilizationResponse;
import com.timetable_api.dto.response.RoomEquipmentResponse;
import com.timetable_api.dto.response.RoomResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/rooms", "/api/facilities"})
@CrossOrigin(origins = "http://localhost:5173")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public ResponseEntity<List<RoomResponse>> getAllRooms(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) String floor,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) Integer maxCapacity) {
        return ResponseEntity.ok(roomService.getAllRooms(
                search == null ? q : search,
                category,
                building,
                floor,
                minCapacity,
                maxCapacity));
    }

    @GetMapping("/summary")
    public ResponseEntity<FacilitySummaryResponse> getSummary() {
        return ResponseEntity.ok(roomService.getSummary());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @PostMapping
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoomResponse> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequest request) {
        return ResponseEntity.ok(roomService.updateRoom(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/equipment")
    public ResponseEntity<List<RoomEquipmentResponse>> getEquipment(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getEquipment(id));
    }

    @PostMapping("/{id}/equipment")
    public ResponseEntity<RoomEquipmentResponse> addEquipment(
            @PathVariable Long id,
            @Valid @RequestBody RoomEquipmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.addEquipment(id, request));
    }

    @PutMapping("/{id}/equipment/{equipmentId}")
    public ResponseEntity<RoomEquipmentResponse> updateEquipment(
            @PathVariable Long id,
            @PathVariable Long equipmentId,
            @Valid @RequestBody RoomEquipmentRequest request) {
        return ResponseEntity.ok(roomService.updateEquipment(id, equipmentId, request));
    }

    @DeleteMapping("/{id}/equipment/{equipmentId}")
    public ResponseEntity<Void> deleteEquipment(
            @PathVariable Long id,
            @PathVariable Long equipmentId) {
        roomService.deleteEquipment(id, equipmentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/timetable")
    public ResponseEntity<List<TimetableEntryResponse>> getTimetable(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getTimetable(id));
    }

    @GetMapping("/{id}/schedule")
    public ResponseEntity<List<TimetableEntryResponse>> getDailySchedule(
            @PathVariable Long id,
            @RequestParam(required = false) String dayOfWeek) {
        return ResponseEntity.ok(roomService.getDailySchedule(id, dayOfWeek));
    }

    @GetMapping("/{id}/utilization")
    public ResponseEntity<FacilityUtilizationResponse> getUtilization(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getUtilization(id));
    }

    @PostMapping("/{id}/conflict-check")
    public ResponseEntity<FacilityConflictResponse> checkConflicts(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.checkConflicts(id));
    }
}
