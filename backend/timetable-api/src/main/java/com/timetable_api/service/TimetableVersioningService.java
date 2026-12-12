package com.timetable_api.service;

import com.timetable_api.entity.Section;
import com.timetable_api.entity.Timetable;
import com.timetable_api.entity.TimetableStatus;
import com.timetable_api.repository.TimetableRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimetableVersioningService {
    private final TimetableRepository timetableRepository;

    public TimetableVersioningService(TimetableRepository timetableRepository) {
        this.timetableRepository = timetableRepository;
    }

    @Transactional
    public void preparePublication(Timetable timetable) {
        if (timetable.getAcademicTerm() == null || timetable.getAcademicYear() == null
                || timetable.getSections().isEmpty()) {
            throw new IllegalArgumentException(
                    "A published timetable requires an academic term, academic year, and at least one section.");
        }

        String scopeKey = scopeKey(timetable.getSections());
        var versions = timetableRepository
                .findByScopeKeyAndAcademicTermIdAndAcademicYearOrderByVersionNumberDesc(
                        scopeKey, timetable.getAcademicTerm().getId(), timetable.getAcademicYear());
        Timetable previous = versions.isEmpty() ? null : versions.get(0);
        if (previous != null && previous.getStatus() == TimetableStatus.PUBLISHED) {
            previous.setStatus(TimetableStatus.SUPERSEDED);
        }

        timetable.setScopeKey(scopeKey);
        timetable.setVersionNumber(versions.stream()
                .mapToInt(Timetable::getVersionNumber)
                .max()
                .orElse(0) + 1);
        timetable.setPreviousVersion(previous);
        timetable.setStatus(TimetableStatus.PUBLISHED);
        timetable.setPublishedAt(LocalDateTime.now());
    }

    private static String scopeKey(Set<Section> sections) {
        String canonical = new TreeSet<>(sections.stream().map(Section::getId).toList())
                .stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required to create a timetable version scope.", exception);
        }
    }
}
