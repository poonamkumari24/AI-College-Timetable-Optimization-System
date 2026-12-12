package com.timetable_api.entity;

import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "scheduling_constraint_config")
public class SchedulingConstraintConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "max_consecutive_teaching_hours", nullable = false)
    private Integer maxConsecutiveTeachingHours = 3;

    @Column(name = "working_start", nullable = false)
    private LocalTime workingStart = LocalTime.of(8, 0);

    @Column(name = "working_end", nullable = false)
    private LocalTime workingEnd = LocalTime.of(17, 0);

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "scheduling_working_days", joinColumns = @JoinColumn(name = "config_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private Set<DayOfWeek> workingDays = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);

    @Column(name = "mandatory_break_enabled", nullable = false)
    private Boolean mandatoryBreakEnabled = true;

    @Column(name = "break_start", nullable = false)
    private LocalTime breakStart = LocalTime.of(13, 0);

    @Column(name = "break_end", nullable = false)
    private LocalTime breakEnd = LocalTime.of(14, 0);

    @Column(name = "friday_blackout_enabled", nullable = false)
    private Boolean fridayBlackoutEnabled = true;

    @Column(name = "friday_latest_end", nullable = false)
    private LocalTime fridayLatestEnd = LocalTime.of(16, 0);

    @Column(name = "minimum_travel_minutes", nullable = false)
    private Integer minimumTravelMinutes = 15;

    @Column(name = "soft_preference_weight", nullable = false)
    private Integer softPreferenceWeight = 100;

    @Column(name = "configured", nullable = false)
    private Boolean configured = false;

    @Column(name = "hard_break_constraint", nullable = false)
    private Boolean hardBreakConstraint = true;

    @Column(name = "hard_friday_constraint", nullable = false)
    private Boolean hardFridayConstraint = true;

    public Long getId() { return id; }
    public int getMaxConsecutiveTeachingHours() { return maxConsecutiveTeachingHours == null ? 3 : maxConsecutiveTeachingHours; }
    public LocalTime getWorkingStart() { return workingStart; }
    public LocalTime getWorkingEnd() { return workingEnd; }
    public Set<DayOfWeek> getWorkingDays() { return workingDays == null ? Set.of() : Set.copyOf(workingDays); }
    public boolean isMandatoryBreakEnabled() { return Boolean.TRUE.equals(mandatoryBreakEnabled); }
    public LocalTime getBreakStart() { return breakStart; }
    public LocalTime getBreakEnd() { return breakEnd; }
    public boolean isFridayBlackoutEnabled() { return Boolean.TRUE.equals(fridayBlackoutEnabled); }
    public LocalTime getFridayLatestEnd() { return fridayLatestEnd; }
    public int getMinimumTravelMinutes() { return minimumTravelMinutes == null ? 0 : minimumTravelMinutes; }
    public int getSoftPreferenceWeight() { return softPreferenceWeight == null ? 100 : softPreferenceWeight; }
    public boolean isHardBreakConstraint() { return Boolean.TRUE.equals(hardBreakConstraint); }
    public boolean isHardFridayConstraint() { return Boolean.TRUE.equals(hardFridayConstraint); }
    public boolean isConfigured() { return Boolean.TRUE.equals(configured); }
    public void setMaxConsecutiveTeachingHours(Integer value) { maxConsecutiveTeachingHours = value; }
    public void setWorkingStart(LocalTime value) { workingStart = value; }
    public void setWorkingEnd(LocalTime value) { workingEnd = value; }
    public void setWorkingDays(Set<DayOfWeek> value) { workingDays = value == null || value.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(value); }
    public void setMandatoryBreakEnabled(Boolean value) { mandatoryBreakEnabled = value; }
    public void setBreakStart(LocalTime value) { breakStart = value; }
    public void setBreakEnd(LocalTime value) { breakEnd = value; }
    public void setFridayBlackoutEnabled(Boolean value) { fridayBlackoutEnabled = value; }
    public void setFridayLatestEnd(LocalTime value) { fridayLatestEnd = value; }
    public void setMinimumTravelMinutes(Integer value) { minimumTravelMinutes = value; }
    public void setSoftPreferenceWeight(Integer value) { softPreferenceWeight = value; }
    public void setHardBreakConstraint(Boolean value) { hardBreakConstraint = value; }
    public void setHardFridayConstraint(Boolean value) { hardFridayConstraint = value; }
    public void setConfigured(Boolean value) { configured = value; }
}
