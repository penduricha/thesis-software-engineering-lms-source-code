package com.example.backend_service.service;

import com.example.backend_service.domain.*;
import com.example.backend_service.dto.ScoreboardDtos.*;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ScoreboardService {

    private final ContestRepository contestRepository;
    private final ContestProblemRepository contestProblemRepository;
    private final ContestParticipantRepository participantRepository;
    private final StudentRepository studentRepository;
    private final SubmissionRepository submissionRepository;

    public ScoreboardService(
            ContestRepository contestRepository,
            ContestProblemRepository contestProblemRepository,
            ContestParticipantRepository participantRepository,
            StudentRepository studentRepository,
            SubmissionRepository submissionRepository
    ) {
        this.contestRepository = contestRepository;
        this.contestProblemRepository = contestProblemRepository;
        this.participantRepository = participantRepository;
        this.studentRepository = studentRepository;
        this.submissionRepository = submissionRepository;
    }

    @Transactional(readOnly = true)
    public ScoreboardResponse getContestScoreboard(Long contestId) {
        Contest contest = contestRepository.findByIdWithProblems(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));

        List<ContestProblem> contestProblems = contestProblemRepository.findByContestIdWithProblem(contestId);
        List<Student> courseStudents = studentRepository
                .findByCourse_CourseIdOrderByFirstNameAscLastNameAsc(contest.getCourse().getCourseId());
        List<ContestParticipant> participants = participantRepository.findByContestIdWithStudent(contestId);
        List<Submission> chronologicalSubmissions = submissionRepository.findByContestIdOrderBySubmittedAtAsc(contestId);

        Map<String, LocalDateTime> startAnchorByStudent = new HashMap<>();
        for (ContestParticipant part : participants) {
            startAnchorByStudent.put(part.getStudent().getStudentId(), part.getJoinedAt());
        }

        Map<String, String> studentNames = new LinkedHashMap<>();
        for (Student st : courseStudents) {
            studentNames.put(st.getStudentId(), st.getFullName());
        }
        for (ContestParticipant part : participants) {
            studentNames.putIfAbsent(part.getStudent().getStudentId(), part.getStudent().getFullName());
        }
        for (Submission sub : chronologicalSubmissions) {
            studentNames.putIfAbsent(sub.getStudent().getStudentId(), sub.getStudent().getFullName());
        }

        return computePureIcpcScoreboard(
                contest,
                contestProblems,
                studentNames,
                startAnchorByStudent,
                chronologicalSubmissions
        );
    }

    /**
     * Tính Bảng xếp hạng chuẩn ICPC 100%:
     * 1. Chỉ bài có Verdict == AC mới được tính Solved (+1).
     * 2. Penalty của bài P (khi đã AC) = số phút tính tới lần AC đầu tiên + penaltyMinutes * số lần nộp sai trước AC.
     *    - Lỗi biên dịch (CE) KHÔNG bị cộng phạt 20 phút.
     *    - Bài chưa AC KHÔNG bị cộng phạt vào tổng Penalty chung.
     * 3. Xếp hạng: solvedCount GIẢM DẦN -> totalPenaltyMinutes TĂNG DẦN -> lastAcceptedAt TĂNG DẦN -> studentId TĂNG DẦN.
     */
    public static ScoreboardResponse computePureIcpcScoreboard(
            Contest contest,
            List<ContestProblem> contestProblems,
            Map<String, String> studentNames,
            Map<String, LocalDateTime> startAnchorByStudent,
            List<Submission> chronologicalSubmissions
    ) {
        int penaltyPerWrong = contest.getPenaltyMinutes();

        Map<Long, Integer> totalSubsPerProblem = new HashMap<>();
        Map<Long, Set<String>> acStudentsPerProblem = new HashMap<>();
        Map<Long, String> firstSolverByProblem = new HashMap<>();
        Map<String, Long> verdictDist = new LinkedHashMap<>();

        Map<String, Map<Long, MutableCell>> matrix = new HashMap<>();
        for (String studentId : studentNames.keySet()) {
            Map<Long, MutableCell> rowMap = new LinkedHashMap<>();
            for (ContestProblem cp : contestProblems) {
                rowMap.put(cp.getProblem().getProblemId(), new MutableCell());
            }
            matrix.put(studentId, rowMap);
        }

        for (Submission sub : chronologicalSubmissions) {
            Verdict v = sub.getVerdict();
            verdictDist.merge(v.name(), 1L, Long::sum);

            String sid = sub.getStudent().getStudentId();
            Long pid = sub.getProblem().getProblemId();
            Map<Long, MutableCell> rowMap = matrix.get(sid);
            if (rowMap == null || !rowMap.containsKey(pid)) {
                continue;
            }

            totalSubsPerProblem.merge(pid, 1, Integer::sum);
            MutableCell cell = rowMap.get(pid);

            // Bỏ qua các lần nộp sau khi sinh viên đã AC bài đó
            if (cell.solved) {
                continue;
            }

            if (v == Verdict.AC) {
                cell.solved = true;
                cell.attempts++;
                cell.acceptedAt = sub.getSubmittedAt();

                LocalDateTime anchor = startAnchorByStudent.getOrDefault(sid, contest.getStartTime());
                long mins = Math.max(0L, Duration.between(anchor, sub.getSubmittedAt()).toMinutes());
                cell.solvedMinute = (int) mins;
                cell.problemPenalty = cell.solvedMinute + cell.wrongBeforeAc * penaltyPerWrong;

                acStudentsPerProblem.computeIfAbsent(pid, k -> new HashSet<>()).add(sid);
                if (!firstSolverByProblem.containsKey(pid)) {
                    firstSolverByProblem.put(pid, sid);
                    cell.firstToSolve = true;
                }
            } else if (v.countsAsPenaltyAttempt()) {
                cell.attempts++;
                cell.wrongBeforeAc++;
            } else if (v == Verdict.CE) {
                // CE vẫn ghi nhận tổng lượt nộp nhưng KHÔNG cộng wrongBeforeAc (chuẩn ICPC)
                cell.attempts++;
            }
        }

        List<UnsortedStanding> unsorted = new ArrayList<>(studentNames.size());
        for (Map.Entry<String, String> entry : studentNames.entrySet()) {
            String sid = entry.getKey();
            String sname = entry.getValue();
            Map<Long, MutableCell> rowMap = matrix.get(sid);

            int solvedCount = 0;
            int totalPenalty = 0;
            LocalDateTime lastAc = null;
            List<ProblemStandingCell> cells = new ArrayList<>(contestProblems.size());

            for (ContestProblem cp : contestProblems) {
                Long pid = cp.getProblem().getProblemId();
                MutableCell mc = rowMap.get(pid);
                if (mc.solved) {
                    solvedCount++;
                    totalPenalty += mc.problemPenalty;
                    if (lastAc == null || mc.acceptedAt.isAfter(lastAc)) {
                        lastAc = mc.acceptedAt;
                    }
                }
                cells.add(new ProblemStandingCell(
                        pid,
                        cp.getProblemLabel(),
                        mc.solved,
                        mc.firstToSolve,
                        mc.attempts,
                        mc.wrongBeforeAc,
                        mc.solved ? mc.solvedMinute : null,
                        mc.solved ? mc.problemPenalty : null
                ));
            }
            unsorted.add(new UnsortedStanding(sid, sname, solvedCount, totalPenalty, lastAc, cells));
        }

        unsorted.sort((a, b) -> {
            if (a.solvedCount != b.solvedCount) {
                return Integer.compare(b.solvedCount, a.solvedCount);
            }
            if (a.totalPenalty != b.totalPenalty) {
                return Integer.compare(a.totalPenalty, b.totalPenalty);
            }
            if (a.lastAc != null && b.lastAc != null && !a.lastAc.equals(b.lastAc)) {
                return a.lastAc.compareTo(b.lastAc);
            }
            return a.studentId.compareTo(b.studentId);
        });

        List<ScoreboardRow> rows = new ArrayList<>(unsorted.size());
        int currentRank = 1;
        for (int i = 0; i < unsorted.size(); i++) {
            UnsortedStanding cur = unsorted.get(i);
            if (i > 0) {
                UnsortedStanding prev = unsorted.get(i - 1);
                if (cur.solvedCount != prev.solvedCount || cur.totalPenalty != prev.totalPenalty) {
                    currentRank = i + 1;
                }
            }
            rows.add(new ScoreboardRow(
                    currentRank,
                    cur.studentId,
                    cur.studentName,
                    cur.solvedCount,
                    cur.totalPenalty,
                    cur.lastAc,
                    cur.cells
            ));
        }

        List<ContestProblemHeader> headers = contestProblems.stream()
                .map(cp -> {
                    Problem p = cp.getProblem();
                    Long pid = p.getProblemId();
                    return new ContestProblemHeader(
                            pid,
                            cp.getProblemLabel(),
                            p.getProblemCode(),
                            p.getTitle(),
                            totalSubsPerProblem.getOrDefault(pid, 0),
                            acStudentsPerProblem.getOrDefault(pid, Set.of()).size()
                    );
                })
                .toList();

        return new ScoreboardResponse(
                contest.getContestId(),
                contest.getTitle(),
                penaltyPerWrong,
                LocalDateTime.now(),
                headers,
                rows,
                verdictDist
        );
    }

    private static final class MutableCell {
        boolean solved = false;
        boolean firstToSolve = false;
        int attempts = 0;
        int wrongBeforeAc = 0;
        int solvedMinute = 0;
        int problemPenalty = 0;
        LocalDateTime acceptedAt = null;
    }

    private record UnsortedStanding(
            String studentId,
            String studentName,
            int solvedCount,
            int totalPenalty,
            LocalDateTime lastAc,
            List<ProblemStandingCell> cells
    ) {
    }
}
