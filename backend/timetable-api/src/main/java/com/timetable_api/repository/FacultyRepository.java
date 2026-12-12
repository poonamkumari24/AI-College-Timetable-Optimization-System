  package com.timetable_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.timetable_api.entity.Faculty;
import com.timetable_api.entity.FacultyStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByEmployeeCodeAndIdNot(String employeeCode, Long id);

    boolean existsByDepartmentId(Long departmentId);

    @Query("""
            select count(f) from Faculty f
            where (:departmentId is null or f.department.id = :departmentId)
            """)
    long countInDepartment(@Param("departmentId") Long departmentId);

    @Query("""
            select count(f) from Faculty f
            where (:departmentId is null or f.department.id = :departmentId)
              and (f.status = :active or f.status is null)
            """)
    long countActiveInDepartment(
            @Param("departmentId") Long departmentId,
            @Param("active") FacultyStatus active);

    @Query("""
            select f.department.name, count(f)
            from Faculty f
            where (:departmentId is null or f.department.id = :departmentId)
            group by f.department.id, f.department.name
            order by f.department.name
            """)
    List<Object[]> countByDepartment(@Param("departmentId") Long departmentId);

    @EntityGraph(attributePaths = "department")
    @Query("""
            select f from Faculty f
            where (:search is null
                or lower(f.name) like lower(concat('%', :search, '%'))
                or lower(f.employeeCode) like lower(concat('%', :search, '%'))
                or lower(f.email) like lower(concat('%', :search, '%')))
              and (:departmentId is null or f.department.id = :departmentId)
              and (:designation is null or lower(f.designation) = lower(:designation))
              and (:status is null or f.status = :status
                   or (f.status is null and :status = com.timetable_api.entity.FacultyStatus.ACTIVE))
            order by f.name
            """)
    List<Faculty> search(
            @Param("search") String search,
            @Param("departmentId") Long departmentId,
            @Param("designation") String designation,
            @Param("status") FacultyStatus status);
}
