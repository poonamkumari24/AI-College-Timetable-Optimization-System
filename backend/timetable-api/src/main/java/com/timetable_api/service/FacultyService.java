package com.timetable_api.service;

import com.timetable_api.entity.Faculty;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.FacultyRepository;
import com.timetable_api.repository.FacultySubjectRepository;
import com.timetable_api.repository.FacultyAvailabilityRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import com.timetable_api.entity.FacultyStatus;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import com.timetable_api.dto.request.FacultyRequest;
import com.timetable_api.entity.Department;
import com.timetable_api.repository.DepartmentRepository;

@Service
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TimetableRepository timetableRepository;

    public FacultyService(
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyAvailabilityRepository availabilityRepository,
            TimetableEntryRepository timetableEntryRepository,
            TimetableRepository timetableRepository) {
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.availabilityRepository = availabilityRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.timetableRepository = timetableRepository;
    }

    @Transactional(readOnly = true)
    public List<Faculty> getAllFaculty(String search, Long departmentId, String designation, FacultyStatus status) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        String normalizedDesignation = designation == null || designation.isBlank() ? null : designation.trim();
        return facultyRepository.search(normalizedSearch, departmentId, normalizedDesignation, status);
    }

    public List<Faculty> getAllFaculty() {
        return getAllFaculty(null, null, null, null);
    }

    @Transactional(readOnly = true)
    public Faculty getFacultyById(Long id) {
        return facultyRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Faculty not found with id: " + id));
    }

   
    @Transactional
    public Faculty createFaculty(FacultyRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String employeeCode = request.getEmployeeCode().trim().toUpperCase();
        if (facultyRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Faculty email is already registered: " + email);
        }
        if (facultyRepository.existsByEmployeeCode(employeeCode)) {
            throw new IllegalArgumentException("Employee code is already registered: " + employeeCode);
        }
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + request.getDepartmentId()));
        Faculty faculty = new Faculty();
        apply(faculty, request, department, employeeCode, email);
        return facultyRepository.save(faculty);
    }

    @Transactional
    public Faculty updateFaculty(Long id, FacultyRequest request) {
        Faculty existingFaculty = getFacultyById(id);
        String email = request.getEmail().trim().toLowerCase();
        String employeeCode = request.getEmployeeCode().trim().toUpperCase();
        if (facultyRepository.existsByEmailAndIdNot(email, id)) {
            throw new IllegalArgumentException("Faculty email is already registered: " + email);
        }
        if (facultyRepository.existsByEmployeeCodeAndIdNot(employeeCode, id)) {
            throw new IllegalArgumentException("Employee code is already registered: " + employeeCode);
        }
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + request.getDepartmentId()));
        apply(existingFaculty, request, department, employeeCode, email);
        return facultyRepository.save(existingFaculty);
    }

    @Transactional
    public Faculty updateStatus(Long id, FacultyStatus status) {
        Faculty faculty = getFacultyById(id);
        faculty.setStatus(status);
        return facultyRepository.save(faculty);
    }

    @Transactional(readOnly = true)
    public double getWeeklyScheduledHours(Long facultyId) {
        Timetable latestTimetable = timetableRepository.findFirstByOrderByIdDesc().orElse(null);
        if (latestTimetable == null) return 0;
        return timetableEntryRepository.findByTimetableIdAndFacultyId(latestTimetable.getId(), facultyId)
                .stream()
                .mapToDouble(FacultyService::getEntryHours)
                .sum();
    }

    @Transactional
    public void deleteFaculty(Long id) {
        Faculty faculty = getFacultyById(id);
        if (timetableEntryRepository.existsByFacultyId(id)) {
            throw new IllegalArgumentException(
                    "This faculty member is used by a saved timetable and cannot be deleted.");
        }
        if (facultySubjectRepository.existsByFacultyId(id)) {
            throw new IllegalArgumentException(
                    "Remove this faculty member's subject assignments before deleting the faculty record.");
        }
        if (availabilityRepository.existsByFacultyId(id)) {
            throw new IllegalArgumentException(
                    "Remove this faculty member's availability records before deleting the faculty record.");
        }
        facultyRepository.delete(faculty);
    }

    private static double getEntryHours(TimetableEntry entry) {
        long minutes = Duration.between(
                parseTime(entry.getTimeSlot().getStartTime()),
                parseTime(entry.getTimeSlot().getEndTime())).toMinutes();
        return minutes / 60.0;
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException exception) {
            return LocalTime.parse(value, DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        }
    }

    private static void apply(Faculty faculty, FacultyRequest request, Department department,
                              String employeeCode, String email) {
        faculty.setName(request.getName().trim());
        faculty.setEmployeeCode(employeeCode);
        faculty.setEmail(email);
        faculty.setDepartment(department);
        faculty.setPhone(normalizeOptional(request.getPhone()));
        faculty.setDesignation(normalizeOptional(request.getDesignation()));
        faculty.setQualification(normalizeOptional(request.getQualification()));
        faculty.setSpecialization(normalizeOptional(request.getSpecialization()));
        faculty.setEmploymentType(normalizeOptional(request.getEmploymentType()));
        faculty.setJoiningDate(request.getJoiningDate());
        faculty.setMaxWeeklyHours(request.getMaxWeeklyHours() == null ? 16 : request.getMaxWeeklyHours());
        faculty.setStatus(request.getStatus());
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}