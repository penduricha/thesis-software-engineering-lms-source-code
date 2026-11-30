package com.example.backend_service.repository;

import com.example.backend_service.domain.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findByProblem_ProblemIdOrderByOrderIndexAsc(Long problemId);

    List<TestCase> findByProblem_ProblemIdAndSampleTrueOrderByOrderIndexAsc(Long problemId);

    long countByProblem_ProblemId(Long problemId);
}
