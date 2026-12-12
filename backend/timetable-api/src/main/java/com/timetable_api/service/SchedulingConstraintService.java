package com.timetable_api.service;

import com.timetable_api.dto.request.SchedulingConstraintRequest;
import com.timetable_api.dto.response.SchedulingConstraintResponse;
import com.timetable_api.entity.SchedulingConstraintConfig;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.SchedulingConstraintConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchedulingConstraintService {
    private final SchedulingConstraintConfigRepository repository;

    public SchedulingConstraintService(SchedulingConstraintConfigRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SchedulingConstraintConfig getCurrent() {
        return repository.findFirstByOrderByIdAsc()
                .orElseGet(() -> repository.save(new SchedulingConstraintConfig()));
    }

    @Transactional(readOnly = true)
    public SchedulingConstraintConfig getExisting() {
        return repository.findFirstByOrderByIdAsc().orElse(null);
    }

    @Transactional
    public SchedulingConstraintResponse update(SchedulingConstraintRequest request) {
        if (!request.workingStart().isBefore(request.workingEnd())) {
            throw new IllegalArgumentException("Working start time must be earlier than working end time.");
        }
        if (request.mandatoryBreakEnabled()
                && (!request.breakStart().isBefore(request.breakEnd())
                || request.breakStart().isBefore(request.workingStart())
                || request.breakEnd().isAfter(request.workingEnd()))) {
            throw new IllegalArgumentException("The mandatory break must be a valid interval inside working hours.");
        }
        if (request.fridayLatestEnd().isBefore(request.workingStart())
                || request.fridayLatestEnd().isAfter(request.workingEnd())) {
            throw new IllegalArgumentException("Friday's latest end time must be inside working hours.");
        }
        if (request.workingDays().isEmpty()) {
            throw new IllegalArgumentException("At least one working day must be configured.");
        }

        SchedulingConstraintConfig config = getCurrent();
        config.setMaxConsecutiveTeachingHours(request.maxConsecutiveTeachingHours());
        config.setWorkingStart(request.workingStart());
        config.setWorkingEnd(request.workingEnd());
        config.setWorkingDays(request.workingDays());
        config.setMandatoryBreakEnabled(request.mandatoryBreakEnabled());
        config.setBreakStart(request.breakStart());
        config.setBreakEnd(request.breakEnd());
        config.setHardBreakConstraint(request.hardBreakConstraint());
        config.setFridayBlackoutEnabled(request.fridayBlackoutEnabled());
        config.setFridayLatestEnd(request.fridayLatestEnd());
        config.setHardFridayConstraint(request.hardFridayConstraint());
        config.setMinimumTravelMinutes(request.minimumTravelMinutes());
        config.setSoftPreferenceWeight(request.softPreferenceWeight());
        config.setConfigured(true);
        return toResponse(repository.save(config));
    }

    @Transactional
    public SchedulingConstraintResponse getResponse() {
        return toResponse(getCurrent());
    }

    private static SchedulingConstraintResponse toResponse(SchedulingConstraintConfig config) {
        return new SchedulingConstraintResponse(
                config.getMaxConsecutiveTeachingHours(),
                config.getWorkingStart(),
                config.getWorkingEnd(),
                config.getWorkingDays(),
                config.isMandatoryBreakEnabled(),
                config.getBreakStart(),
                config.getBreakEnd(),
                config.isHardBreakConstraint(),
                config.isFridayBlackoutEnabled(),
                config.getFridayLatestEnd(),
                config.isHardFridayConstraint(),
                config.getMinimumTravelMinutes(),
                config.getSoftPreferenceWeight(),
                !config.isConfigured());
    }
}
