package com.example.backend_service.repository;

import com.example.backend_service.domain.Difficulty;
import com.example.backend_service.domain.Problem;
import com.example.backend_service.domain.SubjectArea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProblemRepository extends JpaRepository<Problem, Long> {

    boolean existsByProblemCodeIgnoreCase(String problemCode);

    Optional<Problem> findByProblemCodeIgnoreCase(String problemCode);

    @Query("""
            SELECT p FROM Problem p
            LEFT JOIN FETCH p.testCases
            WHERE p.problemId = :problemId
            """)
    Optional<Problem> findByIdWithTestCases(@Param("problemId") Long problemId);

    @Query("""
            SELECT p FROM Problem p
            WHERE (:subjectArea IS NULL OR p.subjectArea = :subjectArea)
              AND (:difficulty IS NULL OR p.difficulty = :difficulty)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.problemCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY p.problemCode ASC
            """)
    List<Problem> searchProblems(
            @Param("subjectArea") SubjectArea subjectArea,
            @Param("difficulty") Difficulty difficulty,
            @Param("keyword") String keyword
    );
}
