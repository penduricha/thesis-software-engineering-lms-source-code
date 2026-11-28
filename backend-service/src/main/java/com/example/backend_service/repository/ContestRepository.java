package com.example.backend_service.repository;

import com.example.backend_service.domain.Contest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContestRepository extends JpaRepository<Contest, Long> {

    @Query("""
            SELECT c FROM Contest c
            JOIN FETCH c.course
            WHERE c.course.courseId = :courseId
            ORDER BY c.startTime DESC
            """)
    List<Contest> findByCourseIdOrderByStartTimeDesc(@Param("courseId") Long courseId);

    @Query("""
            SELECT DISTINCT c FROM Contest c
            JOIN FETCH c.course
            LEFT JOIN FETCH c.contestProblems cp
            LEFT JOIN FETCH cp.problem
            WHERE c.contestId = :contestId
            """)
    Optional<Contest> findByIdWithProblems(@Param("contestId") Long contestId);
}
