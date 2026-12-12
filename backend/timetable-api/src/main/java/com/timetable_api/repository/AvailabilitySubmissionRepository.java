package com.timetable_api.repository;

import com.timetable_api.entity.AvailabilitySubmission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilitySubmissionRepository extends JpaRepository<AvailabilitySubmission, Long> {
    Optional<AvailabilitySubmission> findByFacultyIdAndSemesterId(Long facultyId, Long semesterId);
    Optional<AvailabilitySubmission> findByFacultyIdAndSemesterIsNull(Long facultyId);
    List<AvailabilitySubmission> findBySemesterId(Long semesterId);
    List<AvailabilitySubmission> findBySemesterIsNull();
}
