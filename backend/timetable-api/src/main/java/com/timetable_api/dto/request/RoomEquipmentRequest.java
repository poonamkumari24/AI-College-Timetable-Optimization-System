package com.timetable_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RoomEquipmentRequest {

    @NotBlank(message = "Equipment name is required.")
    @Size(max = 120, message = "Equipment name cannot exceed 120 characters.")
    private String name;

    @Size(max = 80, message = "Equipment type cannot exceed 80 characters.")
    private String equipmentType;

    @Size(max = 20, message = "Status cannot exceed 20 characters.")
    private String status;

    @Size(max = 120, message = "Diagnostic condition cannot exceed 120 characters.")
    private String diagnosticCondition;

    @Size(max = 500, message = "Diagnostic notes cannot exceed 500 characters.")
    private String diagnosticNotes;

    public String getName() { return name; }
    public String getEquipmentType() { return equipmentType; }
    public String getStatus() { return status; }
    public String getDiagnosticCondition() { return diagnosticCondition; }
    public String getDiagnosticNotes() { return diagnosticNotes; }
    public void setName(String name) { this.name = name; }
    public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
    public void setStatus(String status) { this.status = status; }
    public void setDiagnosticCondition(String diagnosticCondition) { this.diagnosticCondition = diagnosticCondition; }
    public void setDiagnosticNotes(String diagnosticNotes) { this.diagnosticNotes = diagnosticNotes; }
}
