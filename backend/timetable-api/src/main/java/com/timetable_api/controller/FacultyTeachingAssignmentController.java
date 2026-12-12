package com.timetable_api.controller;

import com.timetable_api.dto.request.FacultyTeachingAssignmentRequest;
import com.timetable_api.dto.response.FacultyTeachingAssignmentResponse;
import com.timetable_api.entity.Faculty;
import com.timetable_api.entity.FacultyTeachingAssignment;
import com.timetable_api.entity.SectionSubject;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.FacultyTeachingAssignmentRepository;
import com.timetable_api.repository.SectionSubjectRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/faculty-teaching-assignments")
@CrossOrigin(origins = "http://localhost:5173")
public class FacultyTeachingAssignmentController {
    private final FacultyTeachingAssignmentRepository assignmentRepository;
    private final FacultyRepository facultyRepository;
    private final SectionSubjectRepository sectionSubjectRepository;

    public FacultyTeachingAssignmentController(
            FacultyTeachingAssignmentRepository assignmentRepository,
            FacultyRepository facultyRepository,
            SectionSubjectRepository sectionSubjectRepository) {
        this.assignmentRepository = assignmentRepository;
        this.facultyRepository = facultyRepository;
        this.sectionSubjectRepository = sectionSubjectRepository;
    }

    @GetMapping
    public List<FacultyTeachingAssignmentResponse> getAll() {
        return assignmentRepository.findAll().stream()
                .map(FacultyTeachingAssignmentController::toResponse).toList();
    }

    @GetMapping("/faculty/{facultyId}")
    public List<FacultyTeachingAssignmentResponse> getByFaculty(@PathVariable Long facultyId) {
        return assignmentRepository.findByFacultyId(facultyId).stream()
                .map(FacultyTeachingAssignmentController::toResponse).toList();
    }

    @PostMapping
    public ResponseEntity<FacultyTeachingAssignmentResponse> assign(
            @Valid @RequestBody FacultyTeachingAssignmentRequest request) {
        if (assignmentRepository.existsByFacultyIdAndSectionSubjectId(
                request.facultyId(), request.sectionSubjectId())) {
            throw new IllegalArgumentException("This faculty member is already assigned to that section and subject.");
        }
        Faculty faculty = facultyRepository.findById(request.facultyId()).orElseThrow(() ->
                new ResourceNotFoundException("Faculty not found with id: " + request.facultyId()));
        SectionSubject sectionSubject = sectionSubjectRepository.findById(request.sectionSubjectId()).orElseThrow(() ->
                new ResourceNotFoundException("Section-subject requirement not found with id: "
                        + request.sectionSubjectId()));
        FacultyTeachingAssignment assignment = new FacultyTeachingAssignment();
        assignment.setFaculty(faculty);
        assignment.setSectionSubject(sectionSubject);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(assignmentRepository.save(assignment)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        FacultyTeachingAssignment assignment = assignmentRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Faculty teaching assignment not found with id: " + id));
        assignmentRepository.delete(assignment);
        return ResponseEntity.noContent().build();
    }

    private static FacultyTeachingAssignmentResponse toResponse(FacultyTeachingAssignment assignment) {
        SectionSubject requirement = assignment.getSectionSubject();
        return new FacultyTeachingAssignmentResponse(
                assignment.getId(),
                assignment.getFaculty().getId(),
                assignment.getFaculty().getName(),
                requirement.getId(),
                requirement.getSection().getId(),
                requirement.getSection().getName(),
                requirement.getSection().getSemester().getId(),
                requirement.getSection().getSemester().getSemesterNumber(),
                requirement.getSubject().getId(),
                requirement.getSubject().getCode(),
                requirement.getSubject().getName(),
                requirement.getWeeklyPeriods());
    }
}
