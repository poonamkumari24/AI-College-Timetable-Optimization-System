package com.timetable_api.entity;

public enum RoomCategory {
    LECTURE_CLASSROOM,
    TUTORIAL,
    COMPUTER_LAB,
    SCIENCE_LAB,
    AUDITORIUM,
    OTHER;

    public boolean isLab() {
        return this == COMPUTER_LAB || this == SCIENCE_LAB;
    }
}
