package com.timetable_api.entity;

public enum ScheduleDraftStatus {
    DRAFT,
    OPTIMIZING,
    READY_FOR_VALIDATION,
    VALIDATED,
    COMMITTED,
    FAILED,
    DISCARDED
}
