package com.timetable_api.dto.response;

import java.util.List;

public class GenerateTimetableResponse {
    private Long timetableId;
    private String status;
    private String objective;
    private List<TimetableEntryResponse> entries;

    public GenerateTimetableResponse(Long timetableId, String status, String objective,
                                     List<TimetableEntryResponse> entries) {
        this.timetableId = timetableId;
        this.status = status;
        this.objective = objective;
        this.entries = entries;
    }

    public Long getTimetableId() { return timetableId; }
    public String getStatus() { return status; }
    public String getObjective() { return objective; }
    public List<TimetableEntryResponse> getEntries() { return entries; }
}
