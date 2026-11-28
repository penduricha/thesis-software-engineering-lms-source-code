package com.example.backend_service.repository;

import com.example.backend_service.domain.CodeDraft;
import com.example.backend_service.domain.ProgrammingLanguage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodeDraftRepository extends JpaRepository<CodeDraft, Long> {

    Optional<CodeDraft> findByStudent_StudentIdAndContest_ContestIdAndProblem_ProblemIdAndLanguage(
            String studentId,
            Long contestId,
            Long problemId,
            ProgrammingLanguage language
    );

    List<CodeDraft> findByStudent_StudentIdAndContest_ContestId(String studentId, Long contestId);
}
