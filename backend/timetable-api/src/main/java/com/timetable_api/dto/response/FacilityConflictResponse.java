package com.timetable_api.dto.response;

import java.util.List;

public class FacilityConflictResponse {
    private Long roomId;
    private List<Conflict> conflicts;

    public FacilityConflictResponse(Long roomId, List<Conflict> conflicts) {
        this.roomId = roomId;
        this.conflicts = conflicts;
    }

    public Long getRoomId() { return roomId; }
    public List<Conflict> getConflicts() { return conflicts; }

    public static class Conflict {
        private String type;
        private String message;
        private Long timetableEntryId;
        private Long conflictingEntryId;
        private String subjectCode;
        private String subjectName;
        private String sectionName;
        private String dayOfWeek;
        private String startTime;
        private String endTime;

        public Conflict(
                String type,
                String message,
                Long timetableEntryId,
                Long conflictingEntryId,
                String subjectCode,
                String subjectName,
                String sectionName,
                String dayOfWeek,
                String startTime,
                String endTime) {
            this.type = type;
            this.message = message;
            this.timetableEntryId = timetableEntryId;
            this.conflictingEntryId = conflictingEntryId;
            this.subjectCode = subjectCode;
            this.subjectName = subjectName;
            this.sectionName = sectionName;
            this.dayOfWeek = dayOfWeek;
            this.startTime = startTime;
            this.endTime = endTime;
        }

        public String getType() { return type; }
        public String getMessage() { return message; }
        public Long getTimetableEntryId() { return timetableEntryId; }
        public Long getConflictingEntryId() { return conflictingEntryId; }
        public String getSubjectCode() { return subjectCode; }
        public String getSubjectName() { return subjectName; }
        public String getSectionName() { return sectionName; }
        public String getDayOfWeek() { return dayOfWeek; }
        public String getStartTime() { return startTime; }
        public String getEndTime() { return endTime; }
    }
}
