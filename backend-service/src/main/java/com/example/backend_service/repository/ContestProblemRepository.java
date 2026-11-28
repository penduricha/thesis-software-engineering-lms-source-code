package com.example.backend_service.repository;

import com.example.backend_service.domain.ContestProblem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContestProblemRepository extends JpaRepository<ContestProblem, Long> {

    @Query("""
            SELECT cp FROM ContestProblem cp
            JOIN FETCH cp.problem
            WHERE cp.contest.contestId = :contestId
            ORDER BY cp.orderIndex ASC
            """)
    List<ContestProblem> findByContestIdWithProblem(@Param("contestId") Long contestId);

    Optional<ContestProblem> findByContest_ContestIdAndProblem_ProblemId(Long contestId, Long problemId);

    boolean existsByProblem_ProblemId(Long problemId);
}
