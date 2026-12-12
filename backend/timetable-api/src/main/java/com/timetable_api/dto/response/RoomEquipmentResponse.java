package com.timetable_api.dto.response;

import java.time.LocalDate;

public class RoomEquipmentResponse {
    private Long id;
    private Long roomId;
    private String name;
    private String equipmentType;
    private String status;
    private String diagnosticCondition;
    private String diagnosticNotes;
    private LocalDate lastChecked;

    public RoomEquipmentResponse(
            Long id,
            Long roomId,
            String name,
            String equipmentType,
            String status,
            String diagnosticCondition,
            String diagnosticNotes,
            LocalDate lastChecked) {
        this.id = id;
        this.roomId = roomId;
        this.name = name;
        this.equipmentType = equipmentType;
        this.status = status;
        this.diagnosticCondition = diagnosticCondition;
        this.diagnosticNotes = diagnosticNotes;
        this.lastChecked = lastChecked;
    }

    public Long getId() { return id; }
    public Long getRoomId() { return roomId; }
    public String getName() { return name; }
    public String getEquipmentType() { return equipmentType; }
    public String getStatus() { return status; }
    public String getDiagnosticCondition() { return diagnosticCondition; }
    public String getDiagnosticNotes() { return diagnosticNotes; }
    public LocalDate getLastChecked() { return lastChecked; }
}
