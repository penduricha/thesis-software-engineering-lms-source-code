package com.example.backend_service.repository;

import com.example.backend_service.domain.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByCourseCodeIgnoreCase(String courseCode);

    Optional<Course> findByCourseCodeIgnoreCase(String courseCode);

    @Query("""
            SELECT DISTINCT c FROM Course c
            JOIN c.lecturers l
            WHERE l.lecturerId = :lecturerId
            ORDER BY c.startYear DESC, c.semester DESC, c.className ASC
            """)
    List<Course> findByLecturerId(@Param("lecturerId") String lecturerId);
}
