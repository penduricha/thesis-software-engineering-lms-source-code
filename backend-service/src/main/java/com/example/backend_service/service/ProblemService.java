package com.example.backend_service.service;

import com.example.backend_service.domain.*;
import com.example.backend_service.dto.ProblemDtos.*;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.judge.CppJudgeEngine;
import com.example.backend_service.judge.JudgeModels.CaseInput;
import com.example.backend_service.judge.JudgeModels.JudgeSummary;
import com.example.backend_service.repository.ContestProblemRepository;
import com.example.backend_service.repository.LecturerRepository;
import com.example.backend_service.repository.ProblemRepository;
import com.example.backend_service.repository.TestCaseRepository;
import com.example.backend_service.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProblemService {

    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final ContestProblemRepository contestProblemRepository;
    private final LecturerRepository lecturerRepository;
    private final CppJudgeEngine judgeEngine;

    public ProblemService(
            ProblemRepository problemRepository,
            TestCaseRepository testCaseRepository,
            ContestProblemRepository contestProblemRepository,
            LecturerRepository lecturerRepository,
            CppJudgeEngine judgeEngine
    ) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.contestProblemRepository = contestProblemRepository;
        this.lecturerRepository = lecturerRepository;
        this.judgeEngine = judgeEngine;
    }

    @Transactional(readOnly = true)
    public List<ProblemSummaryResponse> searchProblems(SubjectArea subjectArea, Difficulty difficulty, String keyword) {
        List<Problem> problems = problemRepository.searchProblems(subjectArea, difficulty, keyword);
        return problems.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ProblemDetailLecturerResponse getProblemDetailForLecturer(Long problemId) {
        Problem p = problemRepository.findByIdWithTestCases(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập #" + problemId));
        return toLecturerDetail(p);
    }

    @Transactional
    public ProblemDetailLecturerResponse createProblem(AuthenticatedUser user, UpsertProblemRequest req) {
        String code = req.problemCode().trim().toUpperCase();
        if (problemRepository.existsByProblemCodeIgnoreCase(code)) {
            throw new BadRequestException("Mã bài tập '" + code + "' đã tồn tại trong ngân hàng.");
        }
        Lecturer creator = lecturerRepository.findById(user.userId()).orElse(null);

        Problem p = new Problem();
        applyFields(p, req, code);
        p.setCreatedBy(creator);

        Problem saved = problemRepository.save(p);
        return toLecturerDetail(saved);
    }

    @Transactional
    public ProblemDetailLecturerResponse updateProblem(Long problemId, UpsertProblemRequest req) {
        Problem p = problemRepository.findByIdWithTestCases(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập #" + problemId));

        String code = req.problemCode().trim().toUpperCase();
        problemRepository.findByProblemCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getProblemId().equals(problemId)) {
                throw new BadRequestException("Mã bài tập '" + code + "' đã được sử dụng bởi bài khác.");
            }
        });

        applyFields(p, req, code);
        Problem saved = problemRepository.save(p);
        return toLecturerDetail(saved);
    }

    @Transactional
    public void deleteProblem(Long problemId) {
        Problem p = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập #" + problemId));
        if (contestProblemRepository.existsByProblem_ProblemId(problemId)) {
            throw new BadRequestException("Không thể xóa bài tập đang được sử dụng trong một kỳ thi/contest.");
        }
        problemRepository.delete(p);
    }

    public DryRunResponse dryRunSolution(DryRunRequest req) {
        List<CaseInput> inputs = new ArrayList<>(req.testCases().size());
        int idx = 1;
        for (TestCaseDto dto : req.testCases()) {
            inputs.add(new CaseInput(
                    dto.testCaseId(),
                    dto.orderIndex() > 0 ? dto.orderIndex() : idx,
                    dto.stdinData(),
                    dto.expectedOutput()
            ));
            idx++;
        }

        JudgeSummary summary = judgeEngine.judgeSubmission(
                req.language(),
                req.sourceCode(),
                inputs,
                req.timeLimitMs(),
                req.memoryLimitMb()
        );

        List<DryRunCaseResult> caseResults = summary.caseResults().stream()
                .map(cr -> new DryRunCaseResult(
                        cr.orderIndex(),
                        cr.verdict(),
                        cr.executionTimeMs(),
                        cr.outputPreview()
                ))
                .toList();

        return new DryRunResponse(
                summary.overallVerdict(),
                summary.passedTestCount(),
                summary.totalTestCount(),
                summary.maxExecutionTimeMs(),
                summary.compileMessage(),
                caseResults
        );
    }

    private void applyFields(Problem p, UpsertProblemRequest req, String normalizedCode) {
        p.setProblemCode(normalizedCode);
        p.setTitle(req.title().trim());
        p.setSubjectArea(req.subjectArea());
        p.setDifficulty(req.difficulty());
        p.setDescription(req.description());
        p.setInputFormat(req.inputFormat());
        p.setOutputFormat(req.outputFormat());
        p.setConstraintsInfo(req.constraintsInfo());
        p.setTimeLimitMs(req.timeLimitMs());
        p.setMemoryLimitMb(req.memoryLimitMb());
        p.setStarterCodeC(req.starterCodeC() != null && !req.starterCodeC().isBlank()
                ? req.starterCodeC()
                : defaultStarterC());
        p.setStarterCodeCpp(req.starterCodeCpp() != null && !req.starterCodeCpp().isBlank()
                ? req.starterCodeCpp()
                : defaultStarterCpp());

        List<TestCase> entities = new ArrayList<>(req.testCases().size());
        int idx = 1;
        for (TestCaseDto dto : req.testCases()) {
            int order = dto.orderIndex() > 0 ? dto.orderIndex() : idx;
            entities.add(new TestCase(
                    order,
                    dto.stdinData(),
                    dto.expectedOutput(),
                    dto.sample(),
                    dto.explanation()
            ));
            idx++;
        }
        p.replaceTestCases(entities);
    }

    private ProblemSummaryResponse toSummary(Problem p) {
        List<TestCase> tcs = testCaseRepository.findByProblem_ProblemIdOrderByOrderIndexAsc(p.getProblemId());
        int sampleCount = (int) tcs.stream().filter(TestCase::isSample).count();
        return new ProblemSummaryResponse(
                p.getProblemId(),
                p.getProblemCode(),
                p.getTitle(),
                p.getSubjectArea(),
                p.getSubjectArea().getDisplayName(),
                p.getDifficulty(),
                p.getTimeLimitMs(),
                p.getMemoryLimitMb(),
                tcs.size(),
                sampleCount,
                p.getUpdatedAt()
        );
    }

    private ProblemDetailLecturerResponse toLecturerDetail(Problem p) {
        List<TestCaseDto> tcs = p.getTestCases().stream()
                .map(tc -> new TestCaseDto(
                        tc.getTestCaseId(),
                        tc.getOrderIndex(),
                        tc.getStdinData(),
                        tc.getExpectedOutput(),
                        tc.isSample(),
                        tc.getExplanation()
                ))
                .toList();
        return new ProblemDetailLecturerResponse(
                p.getProblemId(),
                p.getProblemCode(),
                p.getTitle(),
                p.getSubjectArea(),
                p.getSubjectArea().getDisplayName(),
                p.getDifficulty(),
                p.getDescription(),
                p.getInputFormat(),
                p.getOutputFormat(),
                p.getConstraintsInfo(),
                p.getTimeLimitMs(),
                p.getMemoryLimitMb(),
                p.getStarterCodeC(),
                p.getStarterCodeCpp(),
                tcs,
                p.getUpdatedAt()
        );
    }

    private static String defaultStarterC() {
        return """
                #include <stdio.h>

                int main(void) {
                    // Nhập dữ liệu từ stdin và in kết quả ra stdout
                    return 0;
                }
                """;
    }

    private static String defaultStarterCpp() {
        return """
                #include <bits/stdc++.h>
                using namespace std;

                int main() {
                    ios::sync_with_stdio(false);
                    cin.tie(nullptr);
                    // Nhập dữ liệu từ cin và in kết quả ra cout
                    return 0;
                }
                """;
    }
}
