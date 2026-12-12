package com.timetable_api.service;

import com.timetable_api.dto.request.TimetableRequest;
import com.timetable_api.dto.response.TimetableConflictResponse;
import com.timetable_api.dto.response.TimetableEntryResponse;
import com.timetable_api.dto.response.TimetableResponse;
import com.timetable_api.dto.response.TimetableSummaryResponse;
import com.timetable_api.dto.response.TimetableValidationResponse;
import com.timetable_api.entity.Section;
import com.timetable_api.entity.Semester;
import com.timetable_api.entity.TimeSlot;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableEntry;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.mapper.TimetableEntryMapper;
import com.timetable_api.mapper.TimetableMapper;
import com.timetable_api.repository.TimeSlotRepository;
import com.timetable_api.repository.TimetableEntryRepository;
import com.timetable_api.repository.TimetableRepository;
import java.io.StringWriter;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimetableService {
    private record TimeRange(String day, LocalTime start, LocalTime end) {}

    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository entryRepository;
    private final TimeSlotRepository timeSlotRepository;

    public TimetableService(
            TimetableRepository timetableRepository,
            TimetableEntryRepository entryRepository,
            TimeSlotRepository timeSlotRepository) {
        this.timetableRepository = timetableRepository;
        this.entryRepository = entryRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> getAllTimetables() {
        return timetableRepository.findAll().stream().map(TimetableMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> getPublishedTimetables(
            Long semesterId,
            Long programId,
            Long departmentId,
            Long sectionId,
            String academicYear) {
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .filter(timetable -> matchesFilters(
                        timetable, semesterId, programId, departmentId, sectionId, academicYear))
                .map(TimetableMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TimetableResponse getLatestPublishedTimetable(Long semesterId) {
        return timetableRepository.findPublishedTimetables(TimetableStatus.PUBLISHED).stream()
                .filter(timetable -> matchesFilters(timetable, semesterId, null, null, null, null))
                .findFirst()
                .map(TimetableMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No published timetable was found for the selected academic scope."));
    }

    @Transactional(readOnly = true)
    public TimetableResponse getTimetableById(Long id) {
        return TimetableMapper.toResponse(requireTimetable(id));
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> getVersions(Long timetableId) {
        Timetable timetable = requireTimetable(timetableId);
        if (timetable.getScopeKey() == null || timetable.getAcademicTerm() == null) {
            return List.of(TimetableMapper.toResponse(timetable));
        }
        return timetableRepository.findByScopeKeyAndAcademicTermIdAndAcademicYearOrderByVersionNumberDesc(
                        timetable.getScopeKey(),
                        timetable.getAcademicTerm().getId(),
                        timetable.getAcademicYear())
                .stream()
                .map(TimetableMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getEntries(
            Long timetableId, Long sectionId, Long facultyId, Long roomId) {
        requireTimetable(timetableId);
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();
        return entryRepository.findByTimetableIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(timetableId)
                .stream()
                .filter(entry -> sectionId == null || sectionId.equals(entry.getSection().getId()))
                .filter(entry -> facultyId == null || facultyId.equals(entry.getFaculty().getId()))
                .filter(entry -> roomId == null || roomId.equals(entry.getRoom().getId()))
                .map(entry -> TimetableEntryMapper.toResponse(entry, timeSlots))
                .toList();
    }

    @Transactional(readOnly = true)
    public TimetableValidationResponse validate(Long timetableId) {
        Timetable timetable = requireTimetable(timetableId);
        List<TimetableEntry> entries = entryRepository.findByTimetableId(timetableId);
        List<TimeSlot> slots = timeSlotRepository.findAll();
        List<TimetableConflictResponse> conflicts = new ArrayList<>();
        List<TimeRange> ranges = new ArrayList<>(entries.size());

        for (TimetableEntry entry : entries) {
            TimeRange range = rangeFor(entry, slots);
            ranges.add(range);
            if (range == null) {
                conflicts.add(new TimetableConflictResponse(
                        "INVALID_SESSION_DURATION",
                        "The session duration extends beyond configured periods.",
                        List.of(entry.getId()),
                        entry.getTimeSlot().getDayOfWeek(),
                        entry.getTimeSlot().getPeriodNumber()));
            }
        }

        for (int firstIndex = 0; firstIndex < entries.size(); firstIndex++) {
            TimetableEntry first = entries.get(firstIndex);
            TimeRange firstRange = ranges.get(firstIndex);
            if (firstRange == null) continue;
            for (int secondIndex = firstIndex + 1; secondIndex < entries.size(); secondIndex++) {
                TimetableEntry second = entries.get(secondIndex);
                TimeRange secondRange = ranges.get(secondIndex);
                if (secondRange == null || !overlaps(firstRange, secondRange)) continue;
                if (first.getSection().getId().equals(second.getSection().getId())) {
                    conflicts.add(conflict("SECTION_OVERLAP",
                            "A section has overlapping published sessions.", first, second));
                }
                if (first.getFaculty().getId().equals(second.getFaculty().getId())) {
                    conflicts.add(conflict("FACULTY_OVERLAP",
                            "A faculty member has overlapping published sessions.", first, second));
                }
                if (first.getRoom().getId().equals(second.getRoom().getId())) {
                    conflicts.add(conflict("ROOM_OVERLAP",
                            "A room has overlapping published sessions.", first, second));
                }
            }
        }
        return new TimetableValidationResponse(conflicts.isEmpty(), conflicts.size(), conflicts);
    }

    @Transactional(readOnly = true)
    public TimetableSummaryResponse getSummary(Long timetableId) {
        Timetable timetable = requireTimetable(timetableId);
        List<TimetableEntry> entries = entryRepository.findByTimetableId(timetableId);
        Set<Long> sections = new HashSet<>();
        Set<Long> subjects = new HashSet<>();
        Set<Long> faculty = new HashSet<>();
        Set<Long> rooms = new HashSet<>();
        timetable.getSections().stream().map(Section::getId).forEach(sections::add);
        for (TimetableEntry entry : entries) {
            sections.add(entry.getSection().getId());
            subjects.add(entry.getSubject().getId());
            faculty.add(entry.getFaculty().getId());
            rooms.add(entry.getRoom().getId());
        }
        TimetableValidationResponse validation = validate(timetableId);
        String status = timetable.getStatus() == null
                ? TimetableStatus.PUBLISHED.name()
                : timetable.getStatus().name();
        return new TimetableSummaryResponse(
                timetableId, status, sections.size(), entries.size(), subjects.size(),
                faculty.size(), rooms.size(), validation.hardConflictCount());
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long timetableId) {
        Timetable timetable = requireTimetable(timetableId);
        StringWriter csv = new StringWriter();
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();
        csv.append("academicYear,day,period,start,end,section,subjectCode,subject,faculty,room,durationPeriods,sessionType\r\n");
        for (TimetableEntry entry : entryRepository.findByTimetableIdOrderByTimeSlotDayOfWeekAscTimeSlotPeriodNumberAsc(
                timetableId)) {
            csv.append(csv(timetable.getAcademicYear())).append(',')
                    .append(csv(entry.getTimeSlot().getDayOfWeek())).append(',')
                    .append(entry.getTimeSlot().getPeriodNumber().toString()).append(',')
                    .append(csv(entry.getTimeSlot().getStartTime())).append(',')
                    .append(csv(endTime(entry, timeSlots))).append(',')
                    .append(csv(entry.getSection().getName())).append(',')
                    .append(csv(entry.getSubject().getCode())).append(',')
                    .append(csv(entry.getSubject().getName())).append(',')
                    .append(csv(entry.getFaculty().getName())).append(',')
                    .append(csv(entry.getRoom().getName())).append(',')
                    .append(Integer.toString(entry.getDurationPeriods())).append(',')
                    .append(csv(entry.getSessionType() == null ? "" : entry.getSessionType().name()))
                    .append("\r\n");
        }
        return csv.toString();
    }

    @Transactional
    public TimetableResponse createTimetable(TimetableRequest request) {
        Timetable timetable = new Timetable();
        timetable.setAcademicYear(request.getAcademicYear());
        timetable.setSemester(request.getSemester());
        timetable.setStatus(TimetableStatus.DRAFT);
        return TimetableMapper.toResponse(timetableRepository.save(timetable));
    }

    @Transactional
    public TimetableResponse updateTimetable(Long id, TimetableRequest request) {
        Timetable timetable = requireTimetable(id);
        requireDraft(timetable);
        timetable.setAcademicYear(request.getAcademicYear());
        timetable.setSemester(request.getSemester());
        return TimetableMapper.toResponse(timetableRepository.save(timetable));
    }

    @Transactional
    public void deleteTimetable(Long id) {
        Timetable timetable = requireTimetable(id);
        requireDraft(timetable);
        timetableRepository.delete(timetable);
    }

    private Timetable requireTimetable(Long id) {
        return timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable not found with id: " + id));
    }

    private static void requireDraft(Timetable timetable) {
        if (timetable.getStatus() != TimetableStatus.DRAFT) {
            throw new IllegalArgumentException(
                    "Published timetable versions are immutable. Create a scheduling revision to make changes.");
        }
    }

    private static boolean matchesFilters(
            Timetable timetable,
            Long semesterId,
            Long programId,
            Long departmentId,
            Long sectionId,
            String academicYear) {
        if (semesterId != null && (timetable.getAcademicTerm() == null
                ? getScopeSections(timetable).stream().noneMatch(section ->
                        semesterId.equals(section.getSemester().getId()))
                : !semesterId.equals(timetable.getAcademicTerm().getId()))) return false;
        if (academicYear != null && !academicYear.equals(timetable.getAcademicYear())) return false;
        List<Section> scopeSections = getScopeSections(timetable);
        if (programId != null && !matchesProgram(timetable, scopeSections, programId)) return false;
        if (departmentId != null && !matchesDepartment(timetable, scopeSections, departmentId)) return false;
        if (sectionId != null) {
            boolean inScope = scopeSections.stream()
                    .anyMatch(section -> sectionId.equals(section.getId()));
            if (!inScope) return false;
        }
        return true;
    }

    private static List<Section> getScopeSections(Timetable timetable) {
        Set<Long> seen = new HashSet<>();
        List<Section> sections = new ArrayList<>();
        for (Section section : timetable.getSections()) {
            if (seen.add(section.getId())) sections.add(section);
        }
        for (TimetableEntry entry : timetable.getEntries()) {
            if (seen.add(entry.getSection().getId())) sections.add(entry.getSection());
        }
        return sections;
    }

    private static boolean matchesProgram(Timetable timetable, List<Section> sections, Long programId) {
        if (timetable.getAcademicTerm() != null && timetable.getAcademicTerm().getProgram() != null) {
            return programId.equals(timetable.getAcademicTerm().getProgram().getId());
        }
        return sections.stream().map(Section::getSemester).map(Semester::getProgram)
                .anyMatch(program -> program != null && programId.equals(program.getId()));
    }

    private static boolean matchesDepartment(Timetable timetable, List<Section> sections, Long departmentId) {
        if (timetable.getAcademicTerm() != null && timetable.getAcademicTerm().getProgram() != null
                && timetable.getAcademicTerm().getProgram().getDepartment() != null) {
            return departmentId.equals(
                    timetable.getAcademicTerm().getProgram().getDepartment().getId());
        }
        return sections.stream().map(Section::getSemester).map(Semester::getProgram)
                .filter(program -> program != null && program.getDepartment() != null)
                .anyMatch(program -> departmentId.equals(program.getDepartment().getId()));
    }

    private static TimeRange rangeFor(TimetableEntry entry, List<TimeSlot> slots) {
        TimeSlot startSlot = entry.getTimeSlot();
        int lastPeriod = startSlot.getPeriodNumber() + entry.getDurationPeriods() - 1;
        TimeSlot endSlot = slots.stream()
                .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(startSlot.getDayOfWeek())
                        && slot.getPeriodNumber() == lastPeriod)
                .findFirst()
                .orElse(null);
        if (endSlot == null) return null;
        try {
            LocalTime start = LocalTime.parse(startSlot.getStartTime());
            LocalTime end = LocalTime.parse(endSlot.getEndTime());
            return start.isBefore(end) ? new TimeRange(startSlot.getDayOfWeek(), start, end) : null;
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static String endTime(TimetableEntry entry, List<TimeSlot> slots) {
        int lastPeriod = entry.getTimeSlot().getPeriodNumber() + entry.getDurationPeriods() - 1;
        return slots.stream()
                .filter(slot -> slot.getDayOfWeek().equalsIgnoreCase(entry.getTimeSlot().getDayOfWeek())
                        && slot.getPeriodNumber() == lastPeriod)
                .map(TimeSlot::getEndTime)
                .findFirst()
                .orElse(entry.getTimeSlot().getEndTime());
    }

    private static boolean overlaps(TimeRange first, TimeRange second) {
        return first.day().equalsIgnoreCase(second.day())
                && first.start().isBefore(second.end())
                && second.start().isBefore(first.end());
    }

    private static TimetableConflictResponse conflict(
            String code, String message, TimetableEntry first, TimetableEntry second) {
        return new TimetableConflictResponse(
                code,
                message,
                List.of(first.getId(), second.getId()),
                first.getTimeSlot().getDayOfWeek(),
                first.getTimeSlot().getPeriodNumber());
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
