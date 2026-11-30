package com.example.backend_service.service;

import com.example.backend_service.domain.*;
import com.example.backend_service.dto.SubmissionDtos.*;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.exception.ForbiddenActionException;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.judge.CppJudgeEngine;
import com.example.backend_service.judge.JudgeModels.CaseInput;
import com.example.backend_service.judge.JudgeModels.CaseResult;
import com.example.backend_service.judge.JudgeModels.CustomRunResult;
import com.example.backend_service.judge.JudgeModels.JudgeSummary;
import com.example.backend_service.repository.*;
import com.example.backend_service.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ContestRepository contestRepository;
    private final ContestProblemRepository contestProblemRepository;
    private final ContestParticipantRepository participantRepository;
    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final StudentRepository studentRepository;
    private final CodeDraftRepository codeDraftRepository;
    private final CppJudgeEngine judgeEngine;

    public SubmissionService(
            SubmissionRepository submissionRepository,
            ContestRepository contestRepository,
            ContestProblemRepository contestProblemRepository,
            ContestParticipantRepository participantRepository,
            ProblemRepository problemRepository,
            TestCaseRepository testCaseRepository,
            StudentRepository studentRepository,
            CodeDraftRepository codeDraftRepository,
            CppJudgeEngine judgeEngine
    ) {
        this.submissionRepository = submissionRepository;
        this.contestRepository = contestRepository;
        this.contestProblemRepository = contestProblemRepository;
        this.participantRepository = participantRepository;
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.studentRepository = studentRepository;
        this.codeDraftRepository = codeDraftRepository;
        this.judgeEngine = judgeEngine;
    }

    @Transactional
    public SubmissionDetailResponse submitSolution(
            AuthenticatedUser user,
            Long contestId,
            SubmitSolutionRequest req
    ) {
        if (!user.isStudent()) {
            throw new ForbiddenActionException("Chỉ sinh viên mới nộp bài thi chính thức.");
        }
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        Student student = studentRepository.findByIdWithCourse(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));

        if (!student.getCourse().getCourseId().equals(contest.getCourse().getCourseId())) {
            throw new ForbiddenActionException("Bạn không thuộc lớp học phần của kỳ thi này.");
        }
        validateLanguageAllowed(contest, req.language());

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(contest.getStartTime()) || now.isAfter(contest.getEndTime())) {
            throw new BadRequestException("Kỳ thi hiện không trong thời gian nhận bài.");
        }

        ContestParticipant participant = participantRepository
                .findByContest_ContestIdAndStudent_StudentId(contestId, student.getStudentId())
                .orElseGet(() -> {
                    if (contest.hasAccessPassword()) {
                        throw new ForbiddenActionException("Bạn chưa mở khóa mật khẩu phòng thi.");
                    }
                    return participantRepository.save(new ContestParticipant(contest, student, now));
                });

        if (ContestService.computeRemainingSeconds(contest, participant, now) <= 0) {
            throw new BadRequestException("Thời gian làm bài của bạn đã hết.");
        }

        ContestProblem cp = contestProblemRepository
                .findByContest_ContestIdAndProblem_ProblemId(contestId, req.problemId())
                .orElseThrow(() -> new BadRequestException("Bài tập không thuộc kỳ thi này."));
        Problem problem = cp.getProblem();

        List<TestCase> testCases = testCaseRepository
                .findByProblem_ProblemIdOrderByOrderIndexAsc(problem.getProblemId());
        if (testCases.isEmpty()) {
            throw new BadRequestException("Bài tập chưa được cấu hình bộ kiểm thử.");
        }

        List<CaseInput> caseInputs = testCases.stream()
                .map(tc -> new CaseInput(
                        tc.getTestCaseId(),
                        tc.getOrderIndex(),
                        tc.getStdinData(),
                        tc.getExpectedOutput()
                ))
                .toList();

        JudgeSummary judgeSummary = judgeEngine.judgeSubmission(
                req.language(),
                req.sourceCode(),
                caseInputs,
                problem.getTimeLimitMs(),
                problem.getMemoryLimitMb()
        );

        Submission submission = new Submission();
        submission.setContest(contest);
        submission.setProblem(problem);
        submission.setStudent(student);
        submission.setLanguage(req.language());
        submission.setSourceCode(req.sourceCode());
        submission.setVerdict(judgeSummary.overallVerdict());
        submission.setPassedTestCount(judgeSummary.passedTestCount());
        submission.setTotalTestCount(judgeSummary.totalTestCount());
        submission.setExecutionTimeMs(judgeSummary.maxExecutionTimeMs());
        submission.setMemoryKb(judgeSummary.estimatedMemoryKb());
        submission.setCompileMessage(judgeSummary.compileMessage());
        submission.setSubmittedAt(now);

        Map<Long, TestCase> tcById = new HashMap<>();
        for (TestCase tc : testCases) {
            tcById.put(tc.getTestCaseId(), tc);
        }

        for (CaseResult cr : judgeSummary.caseResults()) {
            TestCase ref = tcById.get(cr.testCaseId());
            if (ref != null) {
                submission.getTestResults().add(new SubmissionTestResult(
                        submission,
                        ref,
                        cr.orderIndex(),
                        cr.verdict(),
                        cr.executionTimeMs(),
                        cr.outputPreview()
                ));
            }
        }

        Submission saved = submissionRepository.save(submission);
        return toDetailResponse(saved, cp.getProblemLabel(), false);
    }

    @Transactional(readOnly = true)
    public CustomRunResponse runCustomCode(
            AuthenticatedUser user,
            Long contestId,
            CustomRunRequest req
    ) {
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        validateLanguageAllowed(contest, req.language());

        ContestProblem cp = contestProblemRepository
                .findByContest_ContestIdAndProblem_ProblemId(contestId, req.problemId())
                .orElseThrow(() -> new BadRequestException("Bài tập không thuộc kỳ thi này."));

        if (user.isStudent() && contest.hasAccessPassword() && participantRepository
                .findByContest_ContestIdAndStudent_StudentId(contestId, user.userId()).isEmpty()) {
            throw new ForbiddenActionException("Bạn chưa mở khóa phòng thi.");
        }

        Problem problem = cp.getProblem();
        CustomRunResult res = judgeEngine.runCustomInput(
                req.language(),
                req.sourceCode(),
                req.stdinData(),
                problem.getTimeLimitMs(),
                problem.getMemoryLimitMb()
        );
        return new CustomRunResponse(
                res.verdict(),
                res.verdict().getDescription(),
                res.executionTimeMs(),
                res.stdout(),
                res.stderr(),
                res.compileMessage()
        );
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryResponse> listContestSubmissions(AuthenticatedUser user, Long contestId) {
        contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));

        Map<Long, String> labelMap = loadLabelMap(contestId);
        List<Submission> list = user.isLecturer()
                ? submissionRepository.findByContestIdOrderBySubmittedAtDesc(contestId)
                : submissionRepository.findByContestIdAndStudentIdOrderBySubmittedAtDesc(contestId, user.userId());

        return list.stream()
                .map(s -> toSummaryResponse(s, labelMap.getOrDefault(s.getProblem().getProblemId(), "?")))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryResponse> listMyAllSubmissions(AuthenticatedUser user) {
        if (!user.isStudent()) {
            throw new ForbiddenActionException("Chỉ dành cho sinh viên.");
        }
        List<Submission> list = submissionRepository.findByStudentIdOrderBySubmittedAtDesc(user.userId());
        Map<Long, Map<Long, String>> contestLabelCache = new HashMap<>();
        return list.stream().map(s -> {
            Long cid = s.getContest().getContestId();
            Map<Long, String> labelMap = contestLabelCache.computeIfAbsent(cid, this::loadLabelMap);
            return toSummaryResponse(s, labelMap.getOrDefault(s.getProblem().getProblemId(), "?"));
        }).toList();
    }

    @Transactional(readOnly = true)
    public SubmissionDetailResponse getSubmissionDetail(AuthenticatedUser user, Long submissionId) {
        Submission sub = submissionRepository.findByIdWithDetails(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp #" + submissionId));

        if (user.isStudent() && !sub.getStudent().getStudentId().equals(user.userId())) {
            throw new ForbiddenActionException("Bạn không được phép xem mã nguồn bài nộp của sinh viên khác.");
        }

        String label = contestProblemRepository
                .findByContest_ContestIdAndProblem_ProblemId(
                        sub.getContest().getContestId(),
                        sub.getProblem().getProblemId()
                )
                .map(ContestProblem::getProblemLabel)
                .orElse("?");

        return toDetailResponse(sub, label, user.isLecturer());
    }

    @Transactional
    public DraftResponse saveDraft(AuthenticatedUser user, Long contestId, SaveDraftRequest req) {
        if (!user.isStudent()) {
            throw new ForbiddenActionException("Chỉ sinh viên mới lưu nháp bài thi.");
        }
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        Problem problem = problemRepository.findById(req.problemId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập #" + req.problemId()));
        Student student = studentRepository.findById(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));

        CodeDraft draft = codeDraftRepository
                .findByStudent_StudentIdAndContest_ContestIdAndProblem_ProblemIdAndLanguage(
                        user.userId(), contestId, req.problemId(), req.language()
                )
                .orElseGet(() -> {
                    CodeDraft d = new CodeDraft();
                    d.setStudent(student);
                    d.setContest(contest);
                    d.setProblem(problem);
                    d.setLanguage(req.language());
                    return d;
                });

        draft.setSourceCode(req.sourceCode());
        CodeDraft saved = codeDraftRepository.save(draft);
        return new DraftResponse(
                saved.getProblem().getProblemId(),
                saved.getLanguage(),
                saved.getSourceCode(),
                saved.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<DraftResponse> getDrafts(AuthenticatedUser user, Long contestId) {
        if (!user.isStudent()) {
            return List.of();
        }
        return codeDraftRepository.findByStudent_StudentIdAndContest_ContestId(user.userId(), contestId)
                .stream()
                .map(d -> new DraftResponse(
                        d.getProblem().getProblemId(),
                        d.getLanguage(),
                        d.getSourceCode(),
                        d.getUpdatedAt()
                ))
                .toList();
    }

    private void validateLanguageAllowed(Contest contest, ProgrammingLanguage lang) {
        if (lang == ProgrammingLanguage.C && !contest.isAllowC()) {
            throw new BadRequestException("Kỳ thi này không cho phép nộp bằng ngôn ngữ C.");
        }
        if (lang == ProgrammingLanguage.CPP && !contest.isAllowCpp()) {
            throw new BadRequestException("Kỳ thi này không cho phép nộp bằng ngôn ngữ C++.");
        }
    }

    private Map<Long, String> loadLabelMap(Long contestId) {
        Map<Long, String> map = new HashMap<>();
        for (ContestProblem cp : contestProblemRepository.findByContestIdWithProblem(contestId)) {
            map.put(cp.getProblem().getProblemId(), cp.getProblemLabel());
        }
        return map;
    }

    private SubmissionSummaryResponse toSummaryResponse(Submission s, String label) {
        return new SubmissionSummaryResponse(
                s.getSubmissionId(),
                s.getContest().getContestId(),
                s.getContest().getTitle(),
                s.getProblem().getProblemId(),
                label,
                s.getProblem().getProblemCode(),
                s.getProblem().getTitle(),
                s.getStudent().getStudentId(),
                s.getStudent().getFullName(),
                s.getLanguage(),
                s.getVerdict(),
                s.getVerdict().getDescription(),
                s.getPassedTestCount(),
                s.getTotalTestCount(),
                s.getExecutionTimeMs(),
                s.getMemoryKb(),
                s.getSubmittedAt()
        );
    }

    private SubmissionDetailResponse toDetailResponse(Submission s, String label, boolean includeHiddenContent) {
        List<TestCaseVerdictResponse> results = s.getTestResults().stream()
                .map(tr -> {
                    TestCase tc = tr.getTestCase();
                    boolean visible = includeHiddenContent || tc.isSample();
                    return new TestCaseVerdictResponse(
                            tr.getOrderIndex(),
                            tc.isSample(),
                            tr.getVerdict(),
                            tr.getExecutionTimeMs(),
                            visible ? truncatePreview(tc.getStdinData()) : null,
                            visible ? truncatePreview(tc.getExpectedOutput()) : null,
                            visible ? tr.getActualOutputPreview() : null
                    );
                })
                .toList();

        return new SubmissionDetailResponse(
                toSummaryResponse(s, label),
                s.getSourceCode(),
                s.getCompileMessage(),
                results
        );
    }

    private static String truncatePreview(String s) {
        if (s == null) return "";
        return s.length() <= 512 ? s : s.substring(0, 512) + "...";
    }
}
