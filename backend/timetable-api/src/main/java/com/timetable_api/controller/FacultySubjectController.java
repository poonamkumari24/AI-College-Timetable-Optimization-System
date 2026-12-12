package com.timetable_api.controller;

import com.timetable_api.dto.request.FacultySubjectRequest;
import com.timetable_api.dto.response.FacultySubjectResponse;
import com.timetable_api.entity.*;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/faculty-subjects")
@CrossOrigin(origins = "http://localhost:5173")
public class FacultySubjectController {
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyRepository facultyRepository;
    private final SubjectRepository subjectRepository;

    public FacultySubjectController(FacultySubjectRepository facultySubjectRepository,
                                    FacultyRepository facultyRepository,
                                    SubjectRepository subjectRepository) {
        this.facultySubjectRepository = facultySubjectRepository;
        this.facultyRepository = facultyRepository;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping
    public List<FacultySubjectResponse> getAll() {
        return facultySubjectRepository.findAll().stream()
                .map(FacultySubjectController::toResponse).toList();
    }

    @GetMapping("/subject/{subjectId}")
    public List<FacultySubjectResponse> getBySubject(@PathVariable Long subjectId) {
        return facultySubjectRepository.findBySubjectId(subjectId).stream()
                .map(FacultySubjectController::toResponse).toList();
    }

    @GetMapping("/faculty/{facultyId}")
    public List<FacultySubjectResponse> getByFaculty(@PathVariable Long facultyId) {
        return facultySubjectRepository.findByFacultyId(facultyId).stream()
                .map(FacultySubjectController::toResponse).toList();
    }

    @PostMapping
    public ResponseEntity<FacultySubjectResponse> assign(@Valid @RequestBody FacultySubjectRequest request) {
        if (facultySubjectRepository.findByFacultyId(request.getFacultyId()).stream()
                .anyMatch(existing -> existing.getSubject().getId().equals(request.getSubjectId()))) {
            throw new IllegalArgumentException("This subject is already assigned to the faculty member.");
        }
        Faculty faculty = facultyRepository.findById(request.getFacultyId()).orElseThrow(() ->
                new ResourceNotFoundException("Faculty not found with id: " + request.getFacultyId()));
        Subject subject = subjectRepository.findById(request.getSubjectId()).orElseThrow(() ->
                new ResourceNotFoundException("Subject not found with id: " + request.getSubjectId()));
        FacultySubject link = new FacultySubject();
        link.setFaculty(faculty);
        link.setSubject(subject);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(facultySubjectRepository.save(link)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        FacultySubject link = facultySubjectRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Faculty-subject not found with id: " + id));
        facultySubjectRepository.delete(link);
        return ResponseEntity.noContent().build();
    }

    private static FacultySubjectResponse toResponse(FacultySubject link) {
        return new FacultySubjectResponse(
                link.getId(),
                link.getFaculty().getId(),
                link.getFaculty().getName(),
                link.getSubject().getId(),
                link.getSubject().getCode(),
                link.getSubject().getName());
    }
}
