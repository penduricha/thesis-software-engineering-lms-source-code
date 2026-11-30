package com.example.backend_service.repository;

import com.example.backend_service.domain.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.problem
            JOIN FETCH s.student
            JOIN FETCH s.contest
            WHERE s.contest.contestId = :contestId
            ORDER BY s.submittedAt DESC, s.submissionId DESC
            """)
    List<Submission> findByContestIdOrderBySubmittedAtDesc(@Param("contestId") Long contestId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.problem
            JOIN FETCH s.student
            JOIN FETCH s.contest
            WHERE s.contest.contestId = :contestId
              AND s.student.studentId = :studentId
            ORDER BY s.submittedAt DESC, s.submissionId DESC
            """)
    List<Submission> findByContestIdAndStudentIdOrderBySubmittedAtDesc(
            @Param("contestId") Long contestId,
            @Param("studentId") String studentId
    );

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.problem
            JOIN FETCH s.student
            JOIN FETCH s.contest
            WHERE s.student.studentId = :studentId
            ORDER BY s.submittedAt DESC, s.submissionId DESC
            """)
    List<Submission> findByStudentIdOrderBySubmittedAtDesc(@Param("studentId") String studentId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.problem
            JOIN FETCH s.student
            JOIN FETCH s.contest
            LEFT JOIN FETCH s.testResults tr
            LEFT JOIN FETCH tr.testCase
            WHERE s.submissionId = :submissionId
            """)
    Optional<Submission> findByIdWithDetails(@Param("submissionId") Long submissionId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.problem
            JOIN FETCH s.student
            WHERE s.contest.contestId = :contestId
            ORDER BY s.submittedAt ASC, s.submissionId ASC
            """)
    List<Submission> findByContestIdOrderBySubmittedAtAsc(@Param("contestId") Long contestId);
}
