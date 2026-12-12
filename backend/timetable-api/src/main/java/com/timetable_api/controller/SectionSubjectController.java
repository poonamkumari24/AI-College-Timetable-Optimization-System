package com.timetable_api.controller;

import com.timetable_api.dto.request.SectionSubjectRequest;
import com.timetable_api.dto.response.SectionSubjectResponse;
import com.timetable_api.entity.*;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/section-subjects")
@CrossOrigin(origins = "http://localhost:5173")
public class SectionSubjectController {
    private final SectionSubjectRepository sectionSubjectRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;

    public SectionSubjectController(SectionSubjectRepository sectionSubjectRepository,
                                    SectionRepository sectionRepository,
                                    SubjectRepository subjectRepository) {
        this.sectionSubjectRepository = sectionSubjectRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping
    public List<SectionSubjectResponse> getAll() {
        return sectionSubjectRepository.findAll().stream().map(SectionSubjectController::toResponse).toList();
    }

    @GetMapping("/section/{sectionId}")
    public List<SectionSubjectResponse> getBySection(@PathVariable Long sectionId) {
        return sectionSubjectRepository.findBySectionId(sectionId).stream().map(SectionSubjectController::toResponse).toList();
    }

    @PostMapping
    public ResponseEntity<SectionSubjectResponse> assign(@Valid @RequestBody SectionSubjectRequest request) {
        Section section = sectionRepository.findById(request.getSectionId()).orElseThrow(() ->
                new ResourceNotFoundException("Section not found with id: " + request.getSectionId()));
        Subject subject = subjectRepository.findById(request.getSubjectId()).orElseThrow(() ->
                new ResourceNotFoundException("Subject not found with id: " + request.getSubjectId()));
        SectionSubject link = new SectionSubject();
        link.setSection(section);
        link.setSubject(subject);
        link.setWeeklyPeriods(request.getWeeklyPeriods());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(sectionSubjectRepository.save(link)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        SectionSubject link = sectionSubjectRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Section-subject not found with id: " + id));
        sectionSubjectRepository.delete(link);
        return ResponseEntity.noContent().build();
    }

    private static SectionSubjectResponse toResponse(SectionSubject link) {
        return new SectionSubjectResponse(
                link.getId(),
                link.getSection().getId(),
                link.getSection().getName(),
                link.getSection().getSemester().getId(),
                link.getSection().getSemester().getSemesterNumber(),
                link.getSubject().getId(),
                link.getSubject().getCode(),
                link.getSubject().getName(),
                link.getWeeklyPeriods());
    }
}
