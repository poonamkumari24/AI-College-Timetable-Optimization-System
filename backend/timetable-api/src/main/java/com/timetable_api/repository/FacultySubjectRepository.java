package com.timetable_api.repository;

import com.timetable_api.entity.FacultySubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultySubjectRepository extends JpaRepository<FacultySubject, Long> {
    List<FacultySubject> findBySubjectId(Long subjectId);
    List<FacultySubject> findByFacultyId(Long facultyId);
    boolean existsByFacultyId(Long facultyId);
}
