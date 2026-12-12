package com.timetable_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {
    boolean existsByTimetableIdAndSectionIdAndTimeSlotId(
        Long timetableId,
        Long sectionId,
        Long timeSlotId
);

boolean existsByTimetableIdAndFacultyIdAndTimeSlotId(
        Long timetableId,
        Long facultyId,
        Long timeSlotId
);

boolean existsByTimetableIdAndRoomIdAndTimeSlotId(
        Long timetableId,
        Long roomId,
        Long timeSlotId
);

boolean existsByRoomId(Long roomId);

List<TimetableEntry> findByTimetableId(Long timetableId);

List<TimetableEntry> findByTimetableIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(Long timetableId);

List<TimetableEntry> findByTimetableIdAndRoomId(Long timetableId, Long roomId);

boolean existsByFacultyId(Long facultyId);

List<TimetableEntry> findByTimetableIdAndFacultyId(Long timetableId, Long facultyId);

@Query("""
        select entry from TimetableEntry entry
        join fetch entry.timetable timetable
        join fetch entry.section section
        join fetch entry.subject subject
        join fetch entry.faculty faculty
        join fetch entry.room room
        join fetch entry.timeSlot timeSlot
        where timetable.academicYear = :academicYear
          and (timetable.status = :published or timetable.status is null)
        """)
List<TimetableEntry> findActivePublishedEntriesByAcademicYear(
        @Param("academicYear") String academicYear,
        @Param("published") TimetableStatus published);

@Query("""
        select entry.timeSlot.dayOfWeek, count(entry)
        from TimetableEntry entry
        where (entry.timetable.status = :published or entry.timetable.status is null)
          and (:semesterId is null or entry.section.semester.id = :semesterId)
        group by entry.timeSlot.dayOfWeek
        order by entry.timeSlot.dayOfWeek
        """)
List<Object[]> countPublishedEntriesByDay(
        @Param("published") TimetableStatus published,
        @Param("semesterId") Long semesterId);
}