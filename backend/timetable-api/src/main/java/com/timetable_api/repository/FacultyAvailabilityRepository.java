package com.timetable_api.repository;

import com.timetable_api.entity.FacultyAvailability;
import com.timetable_api.entity.FacultyAvailabilityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalTime;
import java.util.List;

public interface FacultyAvailabilityRepository extends JpaRepository<FacultyAvailability, Long> {
    List<FacultyAvailability> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);
    List<FacultyAvailability> findAllByOrderByFacultyIdAscDayOfWeekAscStartTimeAsc();
    boolean existsByFacultyId(Long facultyId);
    List<FacultyAvailability> findByFacultyIdAndSemesterIdOrderByDayOfWeekAscStartTimeAsc(
            Long facultyId, Long semesterId);
    List<FacultyAvailability> findByFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(Long facultyId);
    List<FacultyAvailability> findByFacultyIdAndSemesterIdOrFacultyIdAndSemesterIsNullOrderByDayOfWeekAscStartTimeAsc(
            Long facultyId, Long semesterId, Long sameFacultyId);
    List<FacultyAvailability> findByFacultyIdAndSemesterId(Long facultyId, Long semesterId);
    List<FacultyAvailability> findByFacultyIdAndSemesterIsNull(Long facultyId);
    List<FacultyAvailability> findBySemesterId(Long semesterId);

    @Query("""
            select count(a) > 0 from FacultyAvailability a
            where a.faculty.id = :facultyId
              and a.dayOfWeek = :dayOfWeek
              and (:semesterId is null and a.semester is null
                   or :semesterId is not null and (a.semester.id = :semesterId or a.semester is null))
              and a.startTime < :endTime
              and a.endTime > :startTime
              and (:excludeId is null or a.id <> :excludeId)
            """)
    boolean existsOverlapping(
            @Param("facultyId") Long facultyId,
            @Param("dayOfWeek") String dayOfWeek,
            @Param("semesterId") Long semesterId,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId);
}
