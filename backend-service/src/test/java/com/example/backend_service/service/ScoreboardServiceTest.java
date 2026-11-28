package com.example.backend_service.service;

import com.example.backend_service.domain.*;
import com.example.backend_service.dto.ScoreboardDtos.ScoreboardResponse;
import com.example.backend_service.dto.ScoreboardDtos.ScoreboardRow;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardServiceTest {

    @Test
    void computesPureIcpcStandingsAndExcludesCompileErrorPenalty() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 28, 8, 0, 0);

        Contest contest = new Contest();
        contest.setContestId(1L);
        contest.setTitle("ICPC Regional Practice");
        contest.setStartTime(start);
        contest.setEndTime(start.plusHours(3));
        contest.setDurationMinutes(180);
        contest.setPenaltyMinutes(20);

        Problem pA = new Problem();
        pA.setProblemId(101L);
        pA.setProblemCode("A01");
        pA.setTitle("Problem A");

        Problem pB = new Problem();
        pB.setProblemId(102L);
        pB.setProblemCode("B01");
        pB.setTitle("Problem B");

        List<ContestProblem> cps = List.of(
                new ContestProblem(contest, pA, "A", 1),
                new ContestProblem(contest, pB, "B", 2)
        );

        Student sv1 = new Student();
        sv1.setStudentId("SV001");
        sv1.setLastName("Nguyễn");
        sv1.setFirstName("An");

        Student sv2 = new Student();
        sv2.setStudentId("SV002");
        sv2.setLastName("Trần");
        sv2.setFirstName("Bình");

        Map<String, String> names = new LinkedHashMap<>();
        names.put("SV001", sv1.getFullName());
        names.put("SV002", sv2.getFullName());

        Map<String, LocalDateTime> anchors = Map.of(
                "SV001", start,
                "SV002", start
        );

        // SV001: CE at +5m (0 penalty), WA at +10m (+20m penalty), AC at +15m -> Penalty A = 15 + 20 = 35
        // SV001: TLE on B at +40m (unsolved -> 0 added to total penalty)
        Submission s1 = sub(contest, pA, sv1, Verdict.CE, start.plusMinutes(5));
        Submission s2 = sub(contest, pA, sv1, Verdict.WA, start.plusMinutes(10));
        Submission s3 = sub(contest, pA, sv1, Verdict.AC, start.plusMinutes(15));
        Submission s4 = sub(contest, pB, sv1, Verdict.TLE, start.plusMinutes(40));

        // SV002: AC on A at +30m -> Penalty A = 30 (fewer penalty than 35, so SV002 ranks #1!)
        Submission s5 = sub(contest, pA, sv2, Verdict.AC, start.plusMinutes(30));

        ScoreboardResponse res = ScoreboardService.computePureIcpcScoreboard(
                contest, cps, names, anchors, List.of(s1, s2, s3, s5, s4)
        );

        assertEquals(2, res.rows().size());

        ScoreboardRow rank1 = res.rows().get(0);
        assertEquals(1, rank1.rank());
        assertEquals("SV002", rank1.studentId());
        assertEquals(1, rank1.solvedCount());
        assertEquals(30, rank1.totalPenaltyMinutes());

        ScoreboardRow rank2 = res.rows().get(1);
        assertEquals(2, rank2.rank());
        assertEquals("SV001", rank2.studentId());
        assertEquals(1, rank2.solvedCount());
        assertEquals(35, rank2.totalPenaltyMinutes());
        // SV001 solved A first (+15m vs +30m) -> firstToSolve = true
        assertTrue(rank2.problemCells().get(0).firstToSolve());
    }

    private static Submission sub(Contest c, Problem p, Student s, Verdict v, LocalDateTime at) {
        Submission sub = new Submission();
        sub.setContest(c);
        sub.setProblem(p);
        sub.setStudent(s);
        sub.setLanguage(ProgrammingLanguage.CPP);
        sub.setSourceCode("int main(){}");
        sub.setVerdict(v);
        sub.setSubmittedAt(at);
        return sub;
    }
}
