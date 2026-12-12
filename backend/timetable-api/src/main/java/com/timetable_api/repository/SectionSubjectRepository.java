package com.timetable_api.repository;

import com.timetable_api.entity.SectionSubject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SectionSubjectRepository extends JpaRepository<SectionSubject, Long> {
    List<SectionSubject> findBySectionId(Long sectionId);
    @EntityGraph(attributePaths = {"section", "subject.requiredEquipment"})
    List<SectionSubject> findBySectionIdIn(List<Long> sectionIds);
}
