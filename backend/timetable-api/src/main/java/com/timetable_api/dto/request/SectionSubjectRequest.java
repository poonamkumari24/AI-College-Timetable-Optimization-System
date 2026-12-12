package com.timetable_api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class SectionSubjectRequest {
    @NotNull private Long sectionId;
    @NotNull private Long subjectId;
    @NotNull @Min(1) private Integer weeklyPeriods;

    public Long getSectionId() { return sectionId; }
    public Long getSubjectId() { return subjectId; }
    public Integer getWeeklyPeriods() { return weeklyPeriods; }
    public void setSectionId(Long sectionId) { this.sectionId = sectionId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public void setWeeklyPeriods(Integer weeklyPeriods) { this.weeklyPeriods = weeklyPeriods; }
}
