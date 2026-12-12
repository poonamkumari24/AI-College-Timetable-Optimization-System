package com.timetable_api.repository;

import com.timetable_api.entity.FacultyTeachingAssignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyTeachingAssignmentRepository extends JpaRepository<FacultyTeachingAssignment, Long> {
    List<FacultyTeachingAssignment> findByFacultyId(Long facultyId);
    List<FacultyTeachingAssignment> findBySectionSubjectId(Long sectionSubjectId);
    boolean existsByFacultyIdAndSectionSubjectId(Long facultyId, Long sectionSubjectId);
}
