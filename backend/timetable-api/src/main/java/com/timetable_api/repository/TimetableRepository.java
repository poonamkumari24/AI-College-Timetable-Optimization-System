package com.timetable_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableStatus;
import java.util.List;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    java.util.Optional<Timetable> findFirstByOrderByIdDesc();
    java.util.Optional<Timetable> findFirstByAcademicTermIdOrderByIdDesc(Long academicTermId);

    @Query("""
            select timetable from Timetable timetable
            where timetable.status = :published or timetable.status is null
            order by coalesce(timetable.publishedAt, timetable.createdAt) desc, timetable.id desc
            """)
    List<Timetable> findPublishedTimetables(@Param("published") TimetableStatus published);

    List<Timetable> findByScopeKeyAndAcademicTermIdAndAcademicYearOrderByVersionNumberDesc(
            String scopeKey, Long academicTermId, String academicYear);

    List<Timetable> findByAcademicTermIdAndAcademicYearOrderByIdDesc(
            Long academicTermId, String academicYear);
}