package com.example.backend_service.service;

import com.example.backend_service.domain.*;
import com.example.backend_service.dto.ContestDtos.*;
import com.example.backend_service.dto.ProblemDtos.ProblemDetailStudentResponse;
import com.example.backend_service.dto.ProblemDtos.SampleTestCaseResponse;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.exception.ForbiddenActionException;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.repository.*;
import com.example.backend_service.security.AuthenticatedUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ContestService {

    private final ContestRepository contestRepository;
    private final ContestProblemRepository contestProblemRepository;
    private final ContestParticipantRepository participantRepository;
    private final CourseRepository courseRepository;
    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final StudentRepository studentRepository;
    private final LecturerRepository lecturerRepository;
    private final SubmissionRepository submissionRepository;
    private final PasswordEncoder passwordEncoder;

    public ContestService(
            ContestRepository contestRepository,
            ContestProblemRepository contestProblemRepository,
            ContestParticipantRepository participantRepository,
            CourseRepository courseRepository,
            ProblemRepository problemRepository,
            TestCaseRepository testCaseRepository,
            StudentRepository studentRepository,
            LecturerRepository lecturerRepository,
            SubmissionRepository submissionRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.contestRepository = contestRepository;
        this.contestProblemRepository = contestProblemRepository;
        this.participantRepository = participantRepository;
        this.courseRepository = courseRepository;
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.studentRepository = studentRepository;
        this.lecturerRepository = lecturerRepository;
        this.submissionRepository = submissionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<ContestSummaryResponse> listContests(AuthenticatedUser user, Long courseId) {
        Long effectiveCourseId = courseId;
        if (user.isStudent()) {
            Student st = studentRepository.findByIdWithCourse(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
            effectiveCourseId = st.getCourse().getCourseId();
        }
        if (effectiveCourseId == null) {
            return contestRepository.findAll().stream()
                    .sorted(Comparator.comparing(Contest::getStartTime).reversed())
                    .map(c -> toSummary(c, user))
                    .toList();
        }
        return contestRepository.findByCourseIdOrderByStartTimeDesc(effectiveCourseId)
                .stream()
                .map(c -> toSummary(c, user))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContestDetailResponse getContestDetail(AuthenticatedUser user, Long contestId) {
        Contest contest = contestRepository.findByIdWithProblems(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));

        Long remainingSeconds = null;
        Map<Long, Boolean> solvedMap = new HashMap<>();
        Map<Long, Integer> attemptsMap = new HashMap<>();

        if (user.isStudent()) {
            Student st = studentRepository.findByIdWithCourse(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
            if (!st.getCourse().getCourseId().equals(contest.getCourse().getCourseId())) {
                throw new ForbiddenActionException("Bạn không thuộc lớp học phần của kỳ thi này.");
            }
            Optional<ContestParticipant> partOpt = participantRepository
                    .findByContest_ContestIdAndStudent_StudentId(contestId, user.userId());
            if (contest.hasAccessPassword() && partOpt.isEmpty()) {
                throw new ForbiddenActionException("Vui lòng nhập mật khẩu phòng thi trước khi truy cập đề bài.");
            }
            remainingSeconds = partOpt
                    .map(p -> computeRemainingSeconds(contest, p, LocalDateTime.now()))
                    .orElseGet(() -> Math.max(0L, Duration.between(LocalDateTime.now(), contest.getEndTime()).getSeconds()));

            List<Submission> mySubs = submissionRepository
                    .findByContestIdAndStudentIdOrderBySubmittedAtDesc(contestId, user.userId());
            for (Submission sub : mySubs) {
                Long pid = sub.getProblem().getProblemId();
                attemptsMap.merge(pid, 1, Integer::sum);
                if (sub.getVerdict() == Verdict.AC) {
                    solvedMap.put(pid, true);
                }
            }
        }

        List<ContestProblemItem> items = contest.getContestProblems().stream()
                .sorted(Comparator.comparingInt(ContestProblem::getOrderIndex))
                .map(cp -> {
                    Problem p = cp.getProblem();
                    return new ContestProblemItem(
                            p.getProblemId(),
                            cp.getProblemLabel(),
                            cp.getOrderIndex(),
                            p.getProblemCode(),
                            p.getTitle(),
                            p.getDifficulty(),
                            p.getTimeLimitMs(),
                            p.getMemoryLimitMb(),
                            solvedMap.getOrDefault(p.getProblemId(), false),
                            attemptsMap.getOrDefault(p.getProblemId(), 0)
                    );
                })
                .toList();

        return new ContestDetailResponse(
                toSummary(contest, user),
                LocalDateTime.now(),
                remainingSeconds,
                items
        );
    }

    @Transactional(readOnly = true)
    public ProblemDetailStudentResponse getContestProblemStatement(
            AuthenticatedUser user,
            Long contestId,
            Long problemId
    ) {
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));

        if (user.isStudent()) {
            Student st = studentRepository.findByIdWithCourse(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
            if (!st.getCourse().getCourseId().equals(contest.getCourse().getCourseId())) {
                throw new ForbiddenActionException("Bạn không thuộc lớp của kỳ thi này.");
            }
            if (LocalDateTime.now().isBefore(contest.getStartTime())) {
                throw new ForbiddenActionException("Kỳ thi chưa bắt đầu, chưa thể xem đề bài.");
            }
            if (contest.hasAccessPassword() && participantRepository
                    .findByContest_ContestIdAndStudent_StudentId(contestId, user.userId()).isEmpty()) {
                throw new ForbiddenActionException("Bạn cần mở khóa phòng thi trước khi xem đề bài.");
            }
        }

        ContestProblem cp = contestProblemRepository
                .findByContest_ContestIdAndProblem_ProblemId(contestId, problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Bài tập không nằm trong kỳ thi này."));

        Problem p = cp.getProblem();
        List<SampleTestCaseResponse> samples = testCaseRepository
                .findByProblem_ProblemIdAndSampleTrueOrderByOrderIndexAsc(problemId)
                .stream()
                .map(tc -> new SampleTestCaseResponse(
                        tc.getOrderIndex(),
                        tc.getStdinData(),
                        tc.getExpectedOutput(),
                        tc.getExplanation()
                ))
                .toList();

        return new ProblemDetailStudentResponse(
                p.getProblemId(),
                cp.getProblemLabel(),
                p.getProblemCode(),
                p.getTitle(),
                p.getSubjectArea(),
                p.getDifficulty(),
                p.getDescription(),
                p.getInputFormat(),
                p.getOutputFormat(),
                p.getConstraintsInfo(),
                p.getTimeLimitMs(),
                p.getMemoryLimitMb(),
                p.getStarterCodeC(),
                p.getStarterCodeCpp(),
                samples
        );
    }

    @Transactional
    public JoinContestResponse joinContest(AuthenticatedUser user, Long contestId, JoinContestRequest req) {
        if (!user.isStudent()) {
            throw new ForbiddenActionException("Chỉ tài khoản sinh viên mới thực hiện vào phòng thi.");
        }
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        Student student = studentRepository.findByIdWithCourse(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));

        if (!student.getCourse().getCourseId().equals(contest.getCourse().getCourseId())) {
            throw new ForbiddenActionException("Bạn không thuộc lớp học phần của kỳ thi này.");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(contest.getStartTime())) {
            throw new BadRequestException("Kỳ thi chưa đến giờ mở.");
        }
        if (now.isAfter(contest.getEndTime())) {
            throw new BadRequestException("Kỳ thi đã kết thúc.");
        }

        Optional<ContestParticipant> existing = participantRepository
                .findByContest_ContestIdAndStudent_StudentId(contestId, student.getStudentId());
        if (existing.isPresent()) {
            ContestParticipant part = existing.get();
            return new JoinContestResponse(contestId, part.getJoinedAt(), computeRemainingSeconds(contest, part, now));
        }

        if (contest.hasAccessPassword()) {
            String rawPwd = req != null ? req.accessPassword() : null;
            if (rawPwd == null || !passwordEncoder.matches(rawPwd, contest.getAccessPasswordHash())) {
                throw new BadRequestException("Mật khẩu phòng thi không chính xác.");
            }
        }

        ContestParticipant created = participantRepository.save(new ContestParticipant(contest, student, now));
        return new JoinContestResponse(contestId, created.getJoinedAt(), computeRemainingSeconds(contest, created, now));
    }

    @Transactional
    public ContestDetailResponse createContest(AuthenticatedUser user, UpsertContestRequest req) {
        validateContestRequest(req);
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học phần #" + req.courseId()));
        Lecturer creator = lecturerRepository.findById(user.userId()).orElse(null);

        Contest contest = new Contest();
        contest.setCourse(course);
        contest.setCreatedBy(creator);
        applyContestFields(contest, req);

        Contest saved = contestRepository.save(contest);
        return getContestDetail(user, saved.getContestId());
    }

    @Transactional
    public ContestDetailResponse updateContest(AuthenticatedUser user, Long contestId, UpsertContestRequest req) {
        validateContestRequest(req);
        Contest contest = contestRepository.findByIdWithProblems(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học phần #" + req.courseId()));

        contest.setCourse(course);
        applyContestFields(contest, req);

        Contest saved = contestRepository.save(contest);
        return getContestDetail(user, saved.getContestId());
    }

    @Transactional
    public void deleteContest(Long contestId) {
        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi #" + contestId));
        contestRepository.delete(contest);
    }

    public static long computeRemainingSeconds(Contest contest, ContestParticipant participant, LocalDateTime now) {
        if (contest.getContestType() == ContestType.PRACTICE) {
            return Math.max(0L, Duration.between(now, contest.getEndTime()).getSeconds());
        }
        LocalDateTime personalDeadline = participant.getJoinedAt().plusMinutes(contest.getDurationMinutes());
        LocalDateTime effectiveEnd = personalDeadline.isBefore(contest.getEndTime())
                ? personalDeadline
                : contest.getEndTime();
        return Math.max(0L, Duration.between(now, effectiveEnd).getSeconds());
    }

    private void validateContestRequest(UpsertContestRequest req) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("Thời gian kết thúc phải lớn hơn thời gian bắt đầu.");
        }
        if (!req.allowC() && !req.allowCpp()) {
            throw new BadRequestException("Phải cho phép ít nhất một ngôn ngữ lập trình (C hoặc C++).");
        }
        Set<Long> seenIds = new HashSet<>();
        Set<String> seenLabels = new HashSet<>();
        for (ContestProblemInput p : req.problems()) {
            if (!seenIds.add(p.problemId())) {
                throw new BadRequestException("Danh sách bài tập trong kỳ thi bị trùng problemId=" + p.problemId());
            }
            String label = p.problemLabel().trim().toUpperCase();
            if (!seenLabels.add(label)) {
                throw new BadRequestException("Nhãn bài tập '" + label + "' bị trùng trong kỳ thi.");
            }
        }
    }

    private void applyContestFields(Contest contest, UpsertContestRequest req) {
        contest.setTitle(req.title().trim());
        contest.setContestType(req.contestType());
        contest.setStartTime(req.startTime());
        contest.setEndTime(req.endTime());
        contest.setDurationMinutes(req.durationMinutes());
        contest.setPenaltyMinutes(req.penaltyMinutes());
        contest.setAllowC(req.allowC());
        contest.setAllowCpp(req.allowCpp());

        if (Boolean.TRUE.equals(req.clearPassword())) {
            contest.setAccessPasswordHash(null);
        } else if (req.accessPassword() != null && !req.accessPassword().isBlank()) {
            contest.setAccessPasswordHash(passwordEncoder.encode(req.accessPassword().trim()));
        }

        contest.getContestProblems().clear();
        int idx = 1;
        for (ContestProblemInput item : req.problems()) {
            Problem problem = problemRepository.findById(item.problemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập #" + item.problemId()));
            int order = item.orderIndex() > 0 ? item.orderIndex() : idx;
            contest.getContestProblems().add(new ContestProblem(
                    contest,
                    problem,
                    item.problemLabel().trim().toUpperCase(),
                    order
            ));
            idx++;
        }
    }

    private ContestSummaryResponse toSummary(Contest c, AuthenticatedUser user) {
        LocalDateTime now = LocalDateTime.now();
        String status;
        if (now.isBefore(c.getStartTime())) {
            status = "UPCOMING";
        } else if (now.isAfter(c.getEndTime())) {
            status = "ENDED";
        } else {
            status = "RUNNING";
        }

        boolean joined = false;
        if (user.isStudent()) {
            joined = participantRepository
                    .findByContest_ContestIdAndStudent_StudentId(c.getContestId(), user.userId())
                    .isPresent();
        }

        int problemCount = contestProblemRepository.findByContestIdWithProblem(c.getContestId()).size();
        long participantCount = participantRepository.countByContest_ContestId(c.getContestId());

        return new ContestSummaryResponse(
                c.getContestId(),
                c.getCourse().getCourseId(),
                c.getCourse().getCourseName(),
                c.getCourse().getClassName(),
                c.getTitle(),
                c.getContestType(),
                c.getStartTime(),
                c.getEndTime(),
                c.getDurationMinutes(),
                c.getPenaltyMinutes(),
                c.hasAccessPassword(),
                c.isAllowC(),
                c.isAllowCpp(),
                status,
                problemCount,
                participantCount,
                joined
        );
    }
}
