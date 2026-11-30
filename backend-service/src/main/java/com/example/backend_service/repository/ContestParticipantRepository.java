package com.example.backend_service.repository;

import com.example.backend_service.domain.ContestParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContestParticipantRepository extends JpaRepository<ContestParticipant, Long> {

    Optional<ContestParticipant> findByContest_ContestIdAndStudent_StudentId(Long contestId, String studentId);

    @Query("""
            SELECT cp FROM ContestParticipant cp
            JOIN FETCH cp.student
            WHERE cp.contest.contestId = :contestId
            """)
    List<ContestParticipant> findByContestIdWithStudent(@Param("contestId") Long contestId);

    long countByContest_ContestId(Long contestId);
}
