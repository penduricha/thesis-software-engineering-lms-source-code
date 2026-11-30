package com.example.backend_service.data_init;

import com.example.backend_service.domain.*;
import com.example.backend_service.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Tự động nạp nhanh dữ liệu mẫu bằng JPA cho môi trường dev/demo/Docker khi ánh xạ CSDL lần đầu
 * và bảng {@code lecturers} đang trống (0 bản ghi).
 * <p>
 * Điều khiển qua {@code APP_SEED_ENABLED=true}, {@code APP_SEED_DEFAULT_PASSWORD} (mặc định {@code 123456})
 * và {@code APP_SEED_CONTEST_PASSWORD} (mặc định {@code ICPC2026}).
 * Khi bảng {@code lecturers} đã có dữ liệu thì bỏ qua hoàn toàn để bảo toàn dữ liệu hiện hữu.
 */
@Component
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final int BCRYPT_STRENGTH = 10;

    private static final List<String> ALL_JPA_TABLES = List.of(
            "lecturers",
            "courses",
            "course_lecturers",
            "students",
            "problems",
            "test_cases",
            "contests",
            "contest_problems",
            "contest_participants",
            "submissions",
            "submission_test_results",
            "code_drafts"
    );

    private static final String STARTER_C = """
            #include <stdio.h>

            int main(void) {
                // Đọc dữ liệu từ stdin và in kết quả ra stdout
                return 0;
            }
            """;

    private static final String STARTER_CPP = """
            #include <bits/stdc++.h>
            using namespace std;

            int main() {
                ios::sync_with_stdio(false);
                cin.tie(nullptr);
                // Đọc dữ liệu từ cin và in kết quả ra cout
                return 0;
            }
            """;

    private final JdbcTemplate jdbcTemplate;
    private final LecturerRepository lecturerRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final ProblemRepository problemRepository;
    private final ContestRepository contestRepository;
    private final ContestParticipantRepository participantRepository;
    private final SubmissionRepository submissionRepository;
    private final TransactionTemplate transactionTemplate;

    private final boolean seedEnabled;
    private final String defaultRawPassword;
    private final String defaultContestPassword;

    public DataInitializer(
            JdbcTemplate jdbcTemplate,
            LecturerRepository lecturerRepository,
            CourseRepository courseRepository,
            StudentRepository studentRepository,
            ProblemRepository problemRepository,
            ContestRepository contestRepository,
            ContestParticipantRepository participantRepository,
            SubmissionRepository submissionRepository,
            TransactionTemplate transactionTemplate,
            @Value("${app.seed.enabled:true}") boolean seedEnabled,
            @Value("${app.seed.default-password:123456}") String defaultRawPassword,
            @Value("${app.seed.contest-password:ICPC2026}") String defaultContestPassword
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.lecturerRepository = lecturerRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.problemRepository = problemRepository;
        this.contestRepository = contestRepository;
        this.participantRepository = participantRepository;
        this.submissionRepository = submissionRepository;
        this.transactionTemplate = transactionTemplate;
        this.seedEnabled = seedEnabled;
        this.defaultRawPassword = defaultRawPassword == null ? "" : defaultRawPassword.trim();
        this.defaultContestPassword = defaultContestPassword == null ? "" : defaultContestPassword.trim();
    }

    public String generateHash(String rawText, int strength) {
        return new BCryptPasswordEncoder(strength).encode(rawText);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeData() throws JpaSystemException {
        if (lecturerRepository.count() > 0) {
            reconcileSeedTestCaseOutputs();
            log.info("DataInitializer: CSDL đã có dữ liệu (lecturers > 0), bỏ qua nạp dữ liệu mẫu JPA.");
            return;
        }

        if (!seedEnabled) {
            log.warn("Bảng lecturers đang trống (0 bản ghi), nhưng APP_SEED_ENABLED=false. "
                    + "Đặt APP_SEED_ENABLED=true và APP_SEED_DEFAULT_PASSWORD=... để tự động nạp dữ liệu mẫu C/C++ ICPC.");
            return;
        }

        if (defaultRawPassword.isEmpty()) {
            log.warn("app.seed.enabled=true nhưng APP_SEED_DEFAULT_PASSWORD đang trống; bỏ qua nạp dữ liệu mẫu.");
            return;
        }

        long startNs = System.nanoTime();
        ensureUtf8Mb4Tables();

        // Cùng 1 mật khẩu mẫu => băm BCrypt đúng 1 lần duy nhất rồi dùng lại cho toàn bộ Giảng viên & Sinh viên
        String defaultPasswordHash = generateHash(defaultRawPassword, BCRYPT_STRENGTH);
        String contestPasswordHash = defaultContestPassword.isEmpty()
                ? null
                : generateHash(defaultContestPassword, BCRYPT_STRENGTH);

        LocalDateTime now = LocalDateTime.now();

        transactionTemplate.executeWithoutResult(status -> {
            if (lecturerRepository.count() > 0) {
                return;
            }

            // ===================== 1. Nạp nhanh 4 Giảng viên =====================
            Lecturer gv1 = createLecturer("GV1120009", "Tôn Long Phước", "tonlongphuoc@iuh.edu.vn", "0933227272", defaultPasswordHash);
            Lecturer gv2 = createLecturer("GV1120013", "Nguyễn Thị Hoàng Khánh", "hoangkhanh@iuh.edu.vn", "0903444795", defaultPasswordHash);
            Lecturer gv3 = createLecturer("GV1120050", "Nguyễn Văn Thắng", "vanthang@iuh.edu.vn", "0918153584", defaultPasswordHash);
            Lecturer gv4 = createLecturer("GV1120088", "Lê Hoàng Phúc", "lehoangphuc@iuh.edu.vn", "0977665544", defaultPasswordHash);
            lecturerRepository.saveAll(List.of(gv1, gv2, gv3, gv4));

            // ===================== 2. Nạp nhanh 4 Lớp học phần (4 môn cốt lõi) =====================
            Course courseNmlt = createCourse("IT101-K20A", "DHKTPM20A", "Nhập Môn Lập Trình (C/C++)",
                    SubjectArea.INTRO_PROG, 1, 2026, Set.of(gv1, gv4));
            Course courseKtlt = createCourse("IT102-K20B", "DHKTPM20B", "Kỹ Thuật Lập Trình C/C++",
                    SubjectArea.PROG_TECH, 1, 2026, Set.of(gv3));
            Course courseTrr = createCourse("IT201-K20A", "DHHTTT20A", "Toán Rời Rạc & Lý Thuyết Đồ Thị",
                    SubjectArea.DISCRETE_MATH, 1, 2026, Set.of(gv2));
            Course courseDsa = createCourse("IT202-K20A", "DHKTPM20ATT", "Cấu Trúc Dữ Liệu & Giải Thuật",
                    SubjectArea.DSA, 1, 2026, Set.of(gv1, gv2));
            courseRepository.saveAll(List.of(courseNmlt, courseKtlt, courseTrr, courseDsa));

            // ===================== 3. Nạp nhanh 16 Sinh viên (4 SV / lớp) =====================
            // Chỉ gán student.setCourse(course), không thao tác tập hợp hai chiều để tránh NonUniqueObjectException
            Student svNmlt1 = createStudent("22662381", "Nguyễn Vũ Minh", "Hoàng", "MALE", LocalDate.of(2004, 12, 17), defaultPasswordHash, courseNmlt);
            Student svNmlt2 = createStudent("23636361", "Trần Lê Minh", "Thiện", "MALE", LocalDate.of(2005, 7, 30), defaultPasswordHash, courseNmlt);
            Student svNmlt3 = createStudent("23641105", "Phạm Ngọc Bảo", "Trân", "FEMALE", LocalDate.of(2005, 4, 12), defaultPasswordHash, courseNmlt);
            Student svNmlt4 = createStudent("23648821", "Võ Quốc", "Bảo", "MALE", LocalDate.of(2005, 9, 3), defaultPasswordHash, courseNmlt);

            Student svKtlt1 = createStudent("21130831", "Lê Vũ", "Hưng", "MALE", LocalDate.of(2003, 11, 25), defaultPasswordHash, courseKtlt);
            Student svKtlt2 = createStudent("22662361", "Trần Thanh", "Biên", "MALE", LocalDate.of(2004, 6, 23), defaultPasswordHash, courseKtlt);
            Student svKtlt3 = createStudent("22671019", "Nguyễn Thị Thu", "Hà", "FEMALE", LocalDate.of(2004, 2, 19), defaultPasswordHash, courseKtlt);
            Student svKtlt4 = createStudent("22679902", "Bùi Quốc", "Huy", "MALE", LocalDate.of(2004, 8, 27), defaultPasswordHash, courseKtlt);

            Student svTrr1 = createStudent("21094561", "Đặng Hồ Đức", "Huy", "MALE", LocalDate.of(2003, 2, 19), defaultPasswordHash, courseTrr);
            Student svTrr2 = createStudent("22653310", "Lương Lưu Thanh", "Tú", "MALE", LocalDate.of(2004, 9, 8), defaultPasswordHash, courseTrr);
            Student svTrr3 = createStudent("22654418", "Đặng Ngọc", "Lan", "FEMALE", LocalDate.of(2004, 4, 12), defaultPasswordHash, courseTrr);
            Student svTrr4 = createStudent("22659024", "Nguyễn Minh", "Khoa", "MALE", LocalDate.of(2004, 3, 14), defaultPasswordHash, courseTrr);

            Student svDsa1 = createStudent("23652091", "Trần Long", "Thuận", "MALE", LocalDate.of(2005, 12, 29), defaultPasswordHash, courseDsa);
            Student svDsa2 = createStudent("23634241", "Phạm Hồ Thảo", "Vi", "FEMALE", LocalDate.of(2005, 7, 26), defaultPasswordHash, courseDsa);
            Student svDsa3 = createStudent("23658812", "Từ Quang", "Nhật", "MALE", LocalDate.of(2005, 12, 25), defaultPasswordHash, courseDsa);
            Student svDsa4 = createStudent("23659934", "Trần Thị Bảo", "Ngọc", "FEMALE", LocalDate.of(2005, 7, 21), defaultPasswordHash, courseDsa);

            List<Student> sampleStudents = List.of(
                    svNmlt1, svNmlt2, svNmlt3, svNmlt4,
                    svKtlt1, svKtlt2, svKtlt3, svKtlt4,
                    svTrr1, svTrr2, svTrr3, svTrr4,
                    svDsa1, svDsa2, svDsa3, svDsa4
            );
            studentRepository.saveAll(sampleStudents);

            // ===================== 4. Nạp nhanh 8 Bài tập C/C++ chuẩn ICPC + TestCases =====================
            Problem p1 = createProblem(
                    "NMLT001",
                    "Đếm Số Nguyên Tố Có Tổng Chữ Số Nguyên Tố",
                    SubjectArea.INTRO_PROG,
                    Difficulty.EASY,
                    "Cho hai số nguyên dương L và R (1 <= L <= R <= 10^6). Một số nguyên dương x được gọi là 'Song Nguyên Tố' nếu bản thân x là số nguyên tố VÀ tổng các chữ số của x trong hệ thập phân cũng là một số nguyên tố.\n\nHãy đếm số lượng số Song Nguyên Tố nằm trong đoạn [L, R].",
                    "Một dòng duy nhất chứa hai số nguyên dương L và R cách nhau bởi khoảng trắng.",
                    "In ra một số nguyên duy nhất là số lượng số Song Nguyên Tố trong đoạn [L, R].",
                    "1 <= L <= R <= 1,000,000",
                    1000, 256, gv1,
                    List.of(
                            new TestCase(1, "1 20\n", "5\n", true, "Các số thỏa mãn trong [1, 20] là: 2, 3, 5, 7, 11."),
                            new TestCase(2, "20 50\n", "5\n", true, "Các số thỏa mãn trong [20, 50] là: 23, 29, 41, 43, 47."),
                            new TestCase(3, "1 100\n", "14\n", false, "Test ẩn đoạn nhỏ"),
                            new TestCase(4, "100 1000\n", "75\n", false, "Test ẩn đoạn trung bình")
                    )
            );

            Problem p2 = createProblem(
                    "NMLT002",
                    "Tổng Đan Dấu Chẵn Lẻ Trong Mảng",
                    SubjectArea.INTRO_PROG,
                    Difficulty.EASY,
                    "Cho mảng A gồm N số nguyên. Hãy tính giá trị biểu thức S: với mỗi phần tử A[i], nếu A[i] là số chẵn thì cộng A[i] vào S, ngược lại nếu A[i] là số lẻ thì trừ A[i] khỏi S.\n\nLưu ý: Tổng có thể vượt quá phạm vi kiểu int 32-bit, hãy sử dụng kiểu long long trong C/C++.",
                    "Dòng đầu chứa số nguyên dương N (1 <= N <= 200,000).\nDòng thứ hai chứa N số nguyên A[1..N].",
                    "In ra một số nguyên duy nhất là giá trị S.",
                    "1 <= N <= 200,000\n-10^9 <= A[i] <= 10^9",
                    1000, 256, gv1,
                    List.of(
                            new TestCase(1, "5\n2 3 4 1 6\n", "8\n", true, "2 - 3 + 4 - 1 + 6 = 8."),
                            new TestCase(2, "4\n-2 -3 5 8\n", "4\n", true, "(-2) - (-3) - 5 + 8 = 4."),
                            new TestCase(3, "4\n1000000000 1000000000 1000000000 1000000000\n", "4000000000\n", false, "Kiểm tra tràn số int 32-bit")
                    )
            );

            Problem p3 = createProblem(
                    "KTLT001",
                    "Đếm Điểm Cực Đại Cục Bộ Trên Lưới 2 Chiều",
                    SubjectArea.PROG_TECH,
                    Difficulty.MEDIUM,
                    "Cho ma trận số nguyên A kích thước M dòng x N cột. Phần tử A[i][j] được gọi là cực đại cục bộ nếu nó lớn hơn nghiêm ngặt tất cả các ô kề cạnh (tối đa 4 ô: trên, dưới, trái, phải) nằm trong phạm vi bảng.\n\nHãy đếm số lượng ô cực đại cục bộ của ma trận.",
                    "Dòng đầu chứa hai số nguyên dương M, N (1 <= M, N <= 500).\nM dòng tiếp theo, mỗi dòng chứa N số nguyên.",
                    "In ra một số nguyên duy nhất là số điểm cực đại cục bộ.",
                    "1 <= M, N <= 500\n-10^9 <= A[i][j] <= 10^9",
                    1000, 256, gv3,
                    List.of(
                            new TestCase(1, "3 3\n1 5 2\n4 3 6\n7 2 1\n", "3\n", true, "Các ô cực đại cục bộ có giá trị: 5, 6, 7."),
                            new TestCase(2, "2 2\n5 5\n5 5\n", "0\n", true, "Phải lớn hơn nghiêm ngặt nên kết quả là 0."),
                            new TestCase(3, "1 5\n1 3 2 5 4\n", "2\n", false, "Ma trận 1 dòng: đỉnh tại 3 và 5")
                    )
            );

            Problem p4 = createProblem(
                    "KTLT002",
                    "Quay Lui Phân Tập Con Có Tổng Chia Lệch Nhỏ Nhất",
                    SubjectArea.PROG_TECH,
                    Difficulty.MEDIUM,
                    "Cho N quả cân có khối lượng W[1], W[2], ..., W[N]. Hãy chia N quả cân thành hai nhóm sao cho độ chênh lệch tổng khối lượng giữa hai nhóm là nhỏ nhất có thể.",
                    "Dòng đầu chứa số nguyên dương N (1 <= N <= 20).\nDòng thứ hai chứa N số nguyên dương W[i].",
                    "In ra độ chênh lệch nhỏ nhất tìm được.",
                    "1 <= N <= 20\n1 <= W[i] <= 10^9",
                    1000, 256, gv3,
                    List.of(
                            new TestCase(1, "5\n3 2 7 4 1\n", "1\n", true, "Nhóm {3, 4, 1} = 8 và {7, 2} = 9 => lệch 1."),
                            new TestCase(2, "4\n10 20 15 5\n", "0\n", true, "{10, 15} = 25 và {20, 5} = 25 => lệch 0."),
                            new TestCase(3, "3\n1000000000 1000000000 1000000000\n", "1000000000\n", false, "Kiểm tra kiểu long long")
                    )
            );

            Problem p5 = createProblem(
                    "TRR001",
                    "Tổ Hợp Chập K Của N Theo Modulo Nguyên Tố",
                    SubjectArea.DISCRETE_MATH,
                    Difficulty.MEDIUM,
                    "Cho hai số nguyên không âm N và K (0 <= K <= N <= 100,000). Hãy tính số tổ hợp C(N, K) chia lấy dư cho P = 1,000,000,007.\n\nGợi ý: Áp dụng định lý nhỏ Fermat để tính nghịch đảo modulo bằng lũy thừa nhị phân O(log P).",
                    "Một dòng duy nhất chứa hai số nguyên N và K.",
                    "In ra giá trị C(N, K) mod 1,000,000,007.",
                    "0 <= K <= N <= 100,000",
                    1000, 256, gv2,
                    List.of(
                            new TestCase(1, "5 2\n", "10\n", true, "C(5, 2) = 10."),
                            new TestCase(2, "10 0\n", "1\n", true, "C(10, 0) = 1."),
                            new TestCase(3, "50 25\n", "605552882\n", false, "C(50,25) mod 1000000007"),
                            new TestCase(4, "1000 500\n", "159835829\n", false, "Test ẩn số lớn")
                    )
            );

            Problem p6 = createProblem(
                    "TRR002",
                    "Đếm Số Thành Phần Liên Thông Của Đồ Thị Vô Hướng",
                    SubjectArea.DISCRETE_MATH,
                    Difficulty.EASY,
                    "Cho đồ thị vô hướng gồm N đỉnh (đánh số từ 1 đến N) và M cạnh. Hãy đếm số thành phần liên thông của đồ thị bằng BFS, DFS hoặc Disjoint Set Union (DSU).",
                    "Dòng đầu chứa hai số nguyên N và M (1 <= N <= 100,000; 0 <= M <= 200,000).\nM dòng tiếp theo, mỗi dòng chứa hai số nguyên u, v biểu diễn cạnh nối giữa u và v.",
                    "In ra số thành phần liên thông của đồ thị.",
                    "1 <= N <= 100,000\n0 <= M <= 200,000",
                    1000, 256, gv2,
                    List.of(
                            new TestCase(1, "5 3\n1 2\n2 3\n4 5\n", "2\n", true, "Hai thành phần liên thông: {1,2,3} và {4,5}."),
                            new TestCase(2, "4 0\n", "4\n", true, "Đồ thị rỗng cạnh có 4 đỉnh cô lập."),
                            new TestCase(3, "6 5\n1 2\n2 3\n3 4\n4 5\n5 6\n", "1\n", false, "Đồ thị liên thông hoàn toàn")
                    )
            );

            Problem p7 = createProblem(
                    "DSA001",
                    "Đường Đi Ngắn Nhất Nguồn Đơn (Thuật Toán Dijkstra)",
                    SubjectArea.DSA,
                    Difficulty.HARD,
                    "Cho đồ thị có hướng trọng số dương gồm N đỉnh (đánh số từ 1 đến N) và M cung. Hãy tìm độ dài đường đi ngắn nhất từ đỉnh 1 đến đỉnh N. Nếu không tồn tại đường đi, in ra -1.",
                    "Dòng đầu chứa hai số nguyên dương N, M (1 <= N <= 100,000; 1 <= M <= 200,000).\nM dòng tiếp theo, mỗi dòng chứa ba số nguyên u, v, w mô tả cung u -> v trọng số w (1 <= w <= 10^9).",
                    "In ra một số nguyên duy nhất là khoảng cách ngắn nhất từ đỉnh 1 đến đỉnh N (hoặc -1 nếu không tới được).",
                    "1 <= N <= 100,000; 1 <= M <= 200,000; 1 <= w <= 10^9\nLưu ý sử dụng long long cho mảng khoảng cách.",
                    1500, 256, gv1,
                    List.of(
                            new TestCase(1, "4 5\n1 2 2\n1 3 5\n2 3 1\n2 4 7\n3 4 3\n", "6\n", true, "Đường đi tối ưu: 1 -> 2 -> 3 -> 4 có tổng trọng số 2 + 1 + 3 = 6."),
                            new TestCase(2, "3 1\n1 2 10\n", "-1\n", true, "Không có đường đi tới đỉnh 3."),
                            new TestCase(3, "5 6\n1 2 1000000000\n2 3 1000000000\n3 4 1000000000\n4 5 1000000000\n1 3 1500000000\n3 5 2000000000\n", "3500000000\n", false, "Trọng số vượt int 32-bit: 1->3->5 = 3.5*10^9")
                    )
            );

            Problem p8 = createProblem(
                    "DSA002",
                    "Dãy Con Tăng Nghiêm Ngặt Dài Nhất (LIS O(N log N))",
                    SubjectArea.DSA,
                    Difficulty.MEDIUM,
                    "Cho dãy số nguyên A gồm N phần tử. Hãy tìm độ dài của dãy con tăng nghiêm ngặt dài nhất (Longest Increasing Subsequence).\n\nVới N <= 100,000, sinh viên cần cài đặt thuật toán Quy hoạch động kết hợp Tìm kiếm nhị phân trong O(N log N).",
                    "Dòng đầu chứa số nguyên dương N (1 <= N <= 100,000).\nDòng thứ hai chứa N số nguyên A[1..N].",
                    "In ra độ dài dãy con tăng nghiêm ngặt dài nhất.",
                    "1 <= N <= 100,000\n-10^9 <= A[i] <= 10^9",
                    1000, 256, gv1,
                    List.of(
                            new TestCase(1, "6\n10 9 2 5 3 7\n", "3\n", true, "Một dãy con tăng dài nhất là [2, 5, 7] độ dài 3."),
                            new TestCase(2, "8\n10 22 9 33 21 50 41 60\n", "5\n", true, "LIS: [10, 22, 33, 50, 60] độ dài 5."),
                            new TestCase(3, "5\n5 4 3 2 1\n", "1\n", false, "Dãy giảm nghiêm ngặt")
                    )
            );

            List<Problem> sampleProblems = List.of(p1, p2, p3, p4, p5, p6, p7, p8);
            problemRepository.saveAll(sampleProblems);

            // ===================== 5. Nạp nhanh 4 Kỳ thi / Contest ICPC =====================
            LocalDateTime contestStart = now.minusHours(1);
            LocalDateTime contestEnd = now.plusYears(2);

            Contest contest1 = createContest(
                    courseNmlt,
                    "Luyện Tập Tuần 1 - Nhập Môn Lập Trình C/C++ (ICPC Warmup)",
                    ContestType.PRACTICE,
                    contestStart, contestEnd, 120, null, gv1,
                    List.of(p1, p2)
            );

            Contest contest2 = createContest(
                    courseDsa,
                    "ICPC Contest Giữa Kỳ - Cấu Trúc Dữ Liệu & Giải Thuật",
                    ContestType.MIDTERM,
                    contestStart, contestEnd, 180, contestPasswordHash, gv1,
                    List.of(p5, p6, p7, p8)
            );

            Contest contest3 = createContest(
                    courseKtlt,
                    "Thực Hành Kỹ Thuật Lập Trình - Mảng 2 Chiều & Quay Lui",
                    ContestType.CONTEST,
                    contestStart, contestEnd, 90, null, gv3,
                    List.of(p3, p4)
            );

            Contest contest4 = createContest(
                    courseTrr,
                    "Olympic Toán Rời Rạc & Lý Thuyết Đồ Thị",
                    ContestType.CONTEST,
                    contestStart, contestEnd, 120, null, gv2,
                    List.of(p5, p6)
            );

            List<Contest> sampleContests = List.of(contest1, contest2, contest3, contest4);
            contestRepository.saveAll(sampleContests);

            // ===================== 6. Nạp Thí sinh & Lịch sử Bài nộp ICPC mẫu trên Contest 1 =====================
            LocalDateTime joinTime = contestStart.plusMinutes(5);
            ContestParticipant cp1 = new ContestParticipant(contest1, svNmlt1, joinTime);
            ContestParticipant cp2 = new ContestParticipant(contest1, svNmlt2, joinTime.plusMinutes(2));
            ContestParticipant cp3 = new ContestParticipant(contest1, svNmlt3, joinTime.plusMinutes(4));
            participantRepository.saveAll(List.of(cp1, cp2, cp3));

            Submission sub1 = createSampleSubmission(
                    contest1, p1, svNmlt1, ProgrammingLanguage.CPP,
                    """
                    #include <bits/stdc++.h>
                    using namespace std;
                    bool isPrime(int n) {
                        if (n < 2) return false;
                        for (int i = 2; i * i <= n; ++i) if (n % i == 0) return false;
                        return true;
                    }
                    int sumDig(int n) {
                        int s = 0;
                        while (n) { s += n % 10; n /= 10; }
                        return s;
                    }
                    int main() {
                        int L, R, cnt = 0;
                        cin >> L >> R;
                        for (int x = L; x <= R; ++x)
                            if (isPrime(x) && isPrime(sumDig(x))) ++cnt;
                        cout << cnt << "\\n";
                        return 0;
                    }
                    """,
                    Verdict.AC, 4, 4, 18, 3420, null,
                    contestStart.plusMinutes(14)
            );

            Submission sub2 = createSampleSubmission(
                    contest1, p2, svNmlt1, ProgrammingLanguage.CPP,
                    """
                    #include <bits/stdc++.h>
                    using namespace std;
                    int main() {
                        int n; cin >> n;
                        int s = 0; // Lỗi tràn số int 32-bit ở test ẩn #3
                        for (int i = 0; i < n; ++i) {
                            int x; cin >> x;
                            s += (x % 2 == 0 ? x : -x);
                        }
                        cout << s << "\\n";
                        return 0;
                    }
                    """,
                    Verdict.WA, 2, 3, 15, 3400, null,
                    contestStart.plusMinutes(22)
            );

            Submission sub3 = createSampleSubmission(
                    contest1, p2, svNmlt1, ProgrammingLanguage.CPP,
                    """
                    #include <bits/stdc++.h>
                    using namespace std;
                    int main() {
                        int n; cin >> n;
                        long long s = 0;
                        for (int i = 0; i < n; ++i) {
                            long long x; cin >> x;
                            s += (x % 2 == 0 ? x : -x);
                        }
                        cout << s << "\\n";
                        return 0;
                    }
                    """,
                    Verdict.AC, 3, 3, 21, 3460, null,
                    contestStart.plusMinutes(29)
            );

            Submission sub4 = createSampleSubmission(
                    contest1, p1, svNmlt2, ProgrammingLanguage.C,
                    """
                    #include <stdio.h>
                    int isPrime(int n) {
                        if (n < 2) return 0;
                        for (int i = 2; i * i <= n; ++i) if (n % i == 0) return 0;
                        return 1;
                    }
                    int sumDig(int n) {
                        int s = 0;
                        while (n) { s += n % 10; n /= 10; }
                        return s;
                    }
                    int main(void) {
                        int L, R, cnt = 0;
                        scanf("%d %d", &L, &R);
                        for (int x = L; x <= R; ++x)
                            if (isPrime(x) && isPrime(sumDig(x))) ++cnt;
                        printf("%d\\n", cnt);
                        return 0;
                    }
                    """,
                    Verdict.AC, 4, 4, 9, 1820, null,
                    contestStart.plusMinutes(20)
            );

            Submission sub5 = createSampleSubmission(
                    contest1, p1, svNmlt3, ProgrammingLanguage.C,
                    """
                    #include <stdio.h>
                    int main(void) {
                        printf("Thieu dau cham phay")
                        return 0;
                    }
                    """,
                    Verdict.CE, 0, 4, 0, 0,
                    "main.c: In function 'main':\nmain.c:3:34: error: expected ';' before 'return'",
                    contestStart.plusMinutes(25)
            );

            List<Submission> sampleSubmissions = List.of(sub1, sub2, sub3, sub4, sub5);
            submissionRepository.saveAll(sampleSubmissions);

            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            log.info("DataInitializer: đã nạp nhanh dữ liệu mẫu JPA vào SQL trong {} ms "
                            + "(4 Giảng viên, 4 Lớp học phần, {} Sinh viên, {} Bài tập C/C++, {} Kỳ thi, {} Bài nộp mẫu).",
                    elapsedMs, sampleStudents.size(), sampleProblems.size(), sampleContests.size(), sampleSubmissions.size());
        });
    }

    private void ensureUtf8Mb4Tables() {
        for (String table : ALL_JPA_TABLES) {
            String sql = "ALTER TABLE " + table + " CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
            try {
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.debug("Bỏ qua chuyển charset utf8mb4 cho bảng {} ({})", table, e.getMessage());
            }
        }
    }

    private Lecturer createLecturer(String lecturerId, String fullName, String email,
                                    String phoneNumber, String passwordHash) {
        return new Lecturer(lecturerId, fullName, email, phoneNumber, passwordHash);
    }

    private Course createCourse(String courseCode, String className, String courseName,
                                SubjectArea subjectArea, int semester, int startYear,
                                Set<Lecturer> lecturers) {
        Course course = new Course();
        course.setCourseCode(courseCode);
        course.setClassName(className);
        course.setCourseName(courseName);
        course.setSubjectArea(subjectArea);
        course.setSemester(semester);
        course.setStartYear(startYear);
        course.setEndYear(startYear + 1);
        course.getLecturers().addAll(lecturers);
        return course;
    }

    private Student createStudent(String studentId, String lastName, String firstName,
                                  String gender, LocalDate dateOfBirth, String passwordHash,
                                  Course course) {
        Student student = new Student();
        student.setStudentId(studentId);
        student.setLastName(lastName);
        student.setFirstName(firstName);
        student.setGender(gender);
        student.setDateOfBirth(dateOfBirth);
        student.setPasswordHash(passwordHash);
        student.setCourse(course);
        return student;
    }

    private Problem createProblem(String code, String title, SubjectArea subjectArea,
                                  Difficulty difficulty, String description,
                                  String inputFormat, String outputFormat, String constraintsInfo,
                                  int timeLimitMs, int memoryLimitMb, Lecturer creator,
                                  List<TestCase> testCases) {
        Problem problem = new Problem();
        problem.setProblemCode(code);
        problem.setTitle(title);
        problem.setSubjectArea(subjectArea);
        problem.setDifficulty(difficulty);
        problem.setDescription(description);
        problem.setInputFormat(inputFormat);
        problem.setOutputFormat(outputFormat);
        problem.setConstraintsInfo(constraintsInfo);
        problem.setTimeLimitMs(timeLimitMs);
        problem.setMemoryLimitMb(memoryLimitMb);
        problem.setStarterCodeC(STARTER_C);
        problem.setStarterCodeCpp(STARTER_CPP);
        problem.setCreatedBy(creator);
        problem.replaceTestCases(testCases);
        return problem;
    }

    private Contest createContest(Course course, String title, ContestType contestType,
                                  LocalDateTime startTime, LocalDateTime endTime,
                                  int durationMinutes, String accessPasswordHash,
                                  Lecturer creator, List<Problem> problems) {
        Contest contest = new Contest();
        contest.setCourse(course);
        contest.setTitle(title);
        contest.setContestType(contestType);
        contest.setStartTime(startTime);
        contest.setEndTime(endTime);
        contest.setDurationMinutes(durationMinutes);
        contest.setAccessPasswordHash(accessPasswordHash);
        contest.setPenaltyMinutes(20);
        contest.setAllowC(true);
        contest.setAllowCpp(true);
        contest.setCreatedBy(creator);

        int idx = 0;
        for (Problem p : problems) {
            String label = String.valueOf((char) ('A' + idx));
            contest.getContestProblems().add(new ContestProblem(contest, p, label, idx + 1));
            idx++;
        }
        return contest;
    }

    private Submission createSampleSubmission(Contest contest, Problem problem, Student student,
                                              ProgrammingLanguage language, String sourceCode,
                                              Verdict verdict, int passedTestCount, int totalTestCount,
                                              int executionTimeMs, int memoryKb, String compileMessage,
                                              LocalDateTime submittedAt) {
        Submission sub = new Submission();
        sub.setContest(contest);
        sub.setProblem(problem);
        sub.setStudent(student);
        sub.setLanguage(language);
        sub.setSourceCode(sourceCode);
        sub.setVerdict(verdict);
        sub.setPassedTestCount(passedTestCount);
        sub.setTotalTestCount(totalTestCount);
        sub.setExecutionTimeMs(executionTimeMs);
        sub.setMemoryKb(memoryKb);
        sub.setCompileMessage(compileMessage);
        sub.setSubmittedAt(submittedAt);

        if (verdict != Verdict.CE) {
            int idx = 1;
            for (TestCase tc : problem.getTestCases()) {
                Verdict tcVerdict = idx <= passedTestCount ? Verdict.AC : verdict;
                String preview = tcVerdict == Verdict.AC ? tc.getExpectedOutput().trim() : "(Sai kết quả kiểm thử)";
                sub.getTestResults().add(new SubmissionTestResult(
                        sub, tc, idx, tcVerdict, Math.max(2, executionTimeMs), preview
                ));
                idx++;
            }
        }
        return sub;
    }

    private void reconcileSeedTestCaseOutputs() {
        try {
            jdbcTemplate.update(
                    "UPDATE test_cases tc JOIN problems p ON tc.problem_id = p.problem_id " +
                    "SET tc.expected_output = '5\\n', tc.explanation = 'Các số thỏa mãn trong [20, 50] là: 23, 29, 41, 43, 47.' " +
                    "WHERE p.problem_code = 'NMLT001' AND tc.order_index = 2 AND tc.expected_output = '3\\n'"
            );
            jdbcTemplate.update(
                    "UPDATE test_cases tc JOIN problems p ON tc.problem_id = p.problem_id " +
                    "SET tc.expected_output = '605552882\\n' " +
                    "WHERE p.problem_code = 'TRR001' AND tc.order_index = 3 AND tc.expected_output = '638512834\\n'"
            );
        } catch (Exception ex) {
            log.debug("Bỏ qua đồng bộ test case mẫu: {}", ex.getMessage());
        }
    }
}
