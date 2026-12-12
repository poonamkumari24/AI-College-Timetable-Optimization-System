package com.timetable_api.service;

import com.timetable_api.entity.Subject;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.SubjectRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.stream.Collectors;

import com.timetable_api.dto.request.SubjectRequest;
import com.timetable_api.entity.Department;
import com.timetable_api.repository.DepartmentRepository;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final DepartmentRepository departmentRepository;

    public SubjectService(
            SubjectRepository subjectRepository,
            DepartmentRepository departmentRepository) {
        this.subjectRepository = subjectRepository;
        this.departmentRepository = departmentRepository;
    }

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public Subject getSubjectById(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Subject not found with id: " + id));
    }

    public Subject createSubject(SubjectRequest request) {
        Department department = departmentRepository
                .findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
        "Department not found with id: " + request.getDepartmentId()));

        Subject subject = new Subject();
        subject.setName(request.getName());
        subject.setCode(request.getCode());
        subject.setWeeklyHours(request.getWeeklyHours());
        subject.setDepartment(department);
        subject.setSubjectType(request.getSubjectType());
        subject.setCredits(request.getCredits());
        subject.setSessionDurationPeriods(request.getSessionDurationPeriods());
        subject.setRequiredEquipment(normalizeEquipment(request.getRequiredEquipment()));

        return subjectRepository.save(subject);
    }

    public Subject updateSubject(Long id, SubjectRequest request) {
        Subject existingSubject = getSubjectById(id);

        Department department = departmentRepository
                .findById(request.getDepartmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with id: "
                                        + request.getDepartmentId()));

        existingSubject.setName(request.getName());
        existingSubject.setCode(request.getCode());
        existingSubject.setWeeklyHours(request.getWeeklyHours());
        existingSubject.setDepartment(department);
        existingSubject.setSubjectType(request.getSubjectType());
        existingSubject.setCredits(request.getCredits());
        existingSubject.setSessionDurationPeriods(request.getSessionDurationPeriods());
        existingSubject.setRequiredEquipment(normalizeEquipment(request.getRequiredEquipment()));

        return subjectRepository.save(existingSubject);
    }

    public void deleteSubject(Long id) {
        Subject subject = getSubjectById(id);
        subjectRepository.delete(subject);
    }

    private static LinkedHashSet<String> normalizeEquipment(List<String> names) {
        return names.stream()
                .filter(name -> name != null && !name.isBlank())
                .map(String::trim)
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}