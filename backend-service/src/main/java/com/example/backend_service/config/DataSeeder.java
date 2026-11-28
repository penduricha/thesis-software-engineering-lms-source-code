package com.example.backend_service.config;

import com.example.backend_service.domain.*;
import com.example.backend_service.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements ApplicationRunner {

    private final LecturerRepository lecturerRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final ProblemRepository problemRepository;
    private final ContestRepository contestRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;

    public DataSeeder(
            LecturerRepository lecturerRepository,
            CourseRepository courseRepository,
            StudentRepository studentRepository,
            ProblemRepository problemRepository,
            ContestRepository contestRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.enabled:true}") boolean seedEnabled
    ) {
        this.lecturerRepository = lecturerRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.problemRepository = problemRepository;
        this.contestRepository = contestRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled || lecturerRepository.count() > 0) {
            return;
        }

        String defaultHash = passwordEncoder.encode("123456");

        Lecturer gv1 = lecturerRepository.save(new Lecturer("GV1120009", "Tôn Long Phước", "tonlongphuoc@iuh.edu.vn", "0933227272", defaultHash));
        Lecturer gv2 = lecturerRepository.save(new Lecturer("GV1120013", "Nguyễn Thị Hoàng Khánh", "hoangkhanh@iuh.edu.vn", "0903444795", defaultHash));
        Lecturer gv3 = lecturerRepository.save(new Lecturer("GV1120050", "Nguyễn Văn Thắng", "vanthang@iuh.edu.vn", "0918153584", defaultHash));

        Course c1 = saveCourse("IT101-K20A", "DHKTPM20A", "Nhập Môn Lập Trình (C/C++)", SubjectArea.INTRO_PROG, gv1);
        Course c2 = saveCourse("IT102-K20B", "DHKTPM20B", "Kỹ Thuật Lập Trình C/C++", SubjectArea.PROG_TECH, gv3);
        Course c3 = saveCourse("IT201-K20A", "DHHTTT20A", "Toán Rời Rạc & Lý Thuyết Đồ Thị", SubjectArea.DISCRETE_MATH, gv2);
        Course c4 = saveCourse("IT202-K20A", "DHKTPM20ATT", "Cấu Trúc Dữ Liệu & Giải Thuật", SubjectArea.DSA, gv1);

        saveStudent("22662381", "Nguyễn Vũ Minh", "Hoàng", "MALE", LocalDate.of(2004, 12, 17), defaultHash, c1);
        saveStudent("23636361", "Trần Lê Minh", "Thiện", "MALE", LocalDate.of(2005, 7, 30), defaultHash, c1);
        saveStudent("21130831", "Lê Vũ", "Hưng", "MALE", LocalDate.of(2003, 11, 25), defaultHash, c2);
        saveStudent("22662361", "Trần Thanh", "Biên", "MALE", LocalDate.of(2004, 6, 23), defaultHash, c2);
        saveStudent("21094561", "Đặng Hồ Đức", "Huy", "MALE", LocalDate.of(2003, 2, 19), defaultHash, c3);
        saveStudent("23652091", "Trần Long", "Thuận", "MALE", LocalDate.of(2005, 12, 29), defaultHash, c4);
        saveStudent("23634241", "Phạm Hồ Thảo", "Vi", "FEMALE", LocalDate.of(2005, 7, 26), defaultHash, c4);

        Problem p1 = saveProblem(
                "NMLT001",
                "Số Nguyên Tố Có Tổng Chữ Số Nguyên Tố",
                SubjectArea.INTRO_PROG,
                Difficulty.EASY,
                "Cho hai số nguyên dương L và R. Một số nguyên dương X được gọi là số song nguyên tố nếu bản thân X là số nguyên tố và tổng các chữ số của X trong hệ thập phân cũng là một số nguyên tố.\n\nHãy đếm xem trong đoạn [L, R] có bao nhiêu số song nguyên tố.",
                "Một dòng duy nhất chứa hai số nguyên dương L và R.",
                "In ra một số nguyên duy nhất là số lượng số song nguyên tố trong đoạn [L, R].",
                "1 <= L <= R <= 10^6",
                1000, 256, gv1,
                List.of(
                        new TestCase(1, "1 20\n", "5\n", true, "Các số song nguyên tố trong [1, 20]: 2, 3, 5, 7, 11."),
                        new TestCase(2, "10 30\n", "3\n", true, "Các số thỏa mãn: 11, 23, 29."),
                        new TestCase(3, "1 100\n", "14\n", false, "Hidden test [1, 100]"),
                        new TestCase(4, "100 1000\n", "75\n", false, "Hidden test [100, 1000]")
                )
        );

        Problem p2 = saveProblem(
                "NMLT002",
                "Tổng Dãy Số Chẵn Lẻ Xen Kẽ",
                SubjectArea.INTRO_PROG,
                Difficulty.EASY,
                "Cho mảng A gồm N số nguyên. Hãy tính hiệu S = (Tổng các phần tử có giá trị chẵn) - (Tổng các phần tử có giá trị lẻ) trong mảng.",
                "Dòng đầu chứa số nguyên dương N.\nDòng thứ hai chứa N số nguyên A[1..N].",
                "In ra giá trị S trên một dòng.",
                "1 <= N <= 2*10^5, |A[i]| <= 10^9",
                1000, 256, gv1,
                List.of(
                        new TestCase(1, "5\n2 5 8 3 4\n", "6\n", true, "14 - 8 = 6"),
                        new TestCase(2, "4\n1 3 5 7\n", "-16\n", true, "Không có số chẵn"),
                        new TestCase(3, "6\n1000000000 1000000000 1000000000 1 1 1\n", "2999999997\n", false, "Kiểm tra kiểu long long 64-bit")
                )
        );

        Problem p3 = saveProblem(
                "KTLT001",
                "Xoay Ma Trận Vuông 90 Độ Thuận Chiều Kim Đồng Hồ",
                SubjectArea.PROG_TECH,
                Difficulty.EASY,
                "Cho ma trận vuông A kích thước N x N gồm các số nguyên. Hãy in ra ma trận sau khi xoay 90 độ theo chiều kim đồng hồ.",
                "Dòng đầu chứa số nguyên dương N.\nN dòng tiếp theo mỗi dòng chứa N số nguyên.",
                "In ra N dòng của ma trận sau khi xoay 90 độ.",
                "1 <= N <= 500, |A[i][j]| <= 10^6",
                1000, 256, gv3,
                List.of(
                        new TestCase(1, "3\n1 2 3\n4 5 6\n7 8 9\n", "7 4 1\n8 5 2\n9 6 3\n", true, "Ma trận 3x3"),
                        new TestCase(2, "2\n10 20\n30 40\n", "30 10\n40 20\n", false, "Ma trận 2x2")
                )
        );

        Problem p4 = saveProblem(
                "TRR001",
                "Đếm Thành Phần Liên Thông Của Đồ Thị Vô Hướng",
                SubjectArea.DISCRETE_MATH,
                Difficulty.MEDIUM,
                "Cho đồ thị vô hướng gồm N đỉnh (1..N) và M cạnh. Hãy đếm số thành phần liên thông của đồ thị.",
                "Dòng đầu chứa N và M.\nM dòng tiếp theo mỗi dòng chứa hai đỉnh u, v.",
                "In ra số thành phần liên thông.",
                "1 <= N <= 10^5, 0 <= M <= 2*10^5",
                1000, 256, gv2,
                List.of(
                        new TestCase(1, "5 3\n1 2\n2 3\n4 5\n", "2\n", true, "{1,2,3} và {4,5}"),
                        new TestCase(2, "4 0\n", "4\n", true, "4 đỉnh cô lập"),
                        new TestCase(3, "6 5\n1 2\n2 3\n3 4\n4 5\n5 6\n", "1\n", false, "Liên thông hoàn toàn")
                )
        );

        Problem p5 = saveProblem(
                "DSA001",
                "Đường Đi Ngắn Nhất Dijkstra",
                SubjectArea.DSA,
                Difficulty.HARD,
                "Cho đồ thị có hướng trọng số không âm gồm N đỉnh (1..N) và M cung. Tìm độ dài đường đi ngắn nhất từ 1 đến N (in -1 nếu không có đường đi).",
                "Dòng đầu chứa N và M.\nM dòng tiếp theo mỗi dòng gồm u, v, w.",
                "In ra độ dài đường đi ngắn nhất từ 1 đến N hoặc -1.",
                "2 <= N <= 10^5, 1 <= M <= 2*10^5, 0 <= w <= 10^9",
                1500, 256, gv1,
                List.of(
                        new TestCase(1, "4 5\n1 2 2\n1 3 5\n2 3 1\n2 4 7\n3 4 3\n", "6\n", true, "1 -> 2 -> 3 -> 4 = 6"),
                        new TestCase(2, "3 1\n1 2 10\n", "-1\n", true, "Không tới được đỉnh 3"),
                        new TestCase(3, "5 6\n1 2 1000000000\n2 3 1000000000\n3 4 1000000000\n4 5 1000000000\n1 5 5000000000\n1 3 1500000000\n", "3500000000\n", false, "Kiểm tra tràn 32-bit int")
                )
        );

        Contest contest1 = new Contest();
        contest1.setCourse(c1);
        contest1.setTitle("Luyện Tập Tuần 1 - Nhập Môn Lập Trình C/C++ (ICPC Warmup)");
        contest1.setContestType(ContestType.PRACTICE);
        contest1.setStartTime(LocalDateTime.now().minusDays(7));
        contest1.setEndTime(LocalDateTime.now().plusDays(180));
        contest1.setDurationMinutes(120);
        contest1.setPenaltyMinutes(20);
        contest1.setAllowC(true);
        contest1.setAllowCpp(true);
        contest1.setCreatedBy(gv1);
        contest1.getContestProblems().add(new ContestProblem(contest1, p1, "A", 1));
        contest1.getContestProblems().add(new ContestProblem(contest1, p2, "B", 2));
        contestRepository.save(contest1);

        Contest contest2 = new Contest();
        contest2.setCourse(c4);
        contest2.setTitle("ICPC Contest Giữa Kỳ - Cấu Trúc Dữ Liệu & Giải Thuật");
        contest2.setContestType(ContestType.MIDTERM);
        contest2.setStartTime(LocalDateTime.now().minusDays(2));
        contest2.setEndTime(LocalDateTime.now().plusDays(90));
        contest2.setDurationMinutes(180);
        contest2.setAccessPasswordHash(passwordEncoder.encode("ICPC2026"));
        contest2.setPenaltyMinutes(20);
        contest2.setAllowC(true);
        contest2.setAllowCpp(true);
        contest2.setCreatedBy(gv1);
        contest2.getContestProblems().add(new ContestProblem(contest2, p3, "A", 1));
        contest2.getContestProblems().add(new ContestProblem(contest2, p4, "B", 2));
        contest2.getContestProblems().add(new ContestProblem(contest2, p5, "C", 3));
        contestRepository.save(contest2);
    }

    private Course saveCourse(String code, String className, String name, SubjectArea area, Lecturer gv) {
        Course c = new Course();
        c.setCourseCode(code);
        c.setClassName(className);
        c.setCourseName(name);
        c.setSubjectArea(area);
        c.setSemester(1);
        c.setStartYear(2026);
        c.setEndYear(2027);
        c.getLecturers().add(gv);
        return courseRepository.save(c);
    }

    private void saveStudent(String id, String lastName, String firstName, String gender, LocalDate dob, String pwdHash, Course course) {
        Student s = new Student();
        s.setStudentId(id);
        s.setLastName(lastName);
        s.setFirstName(firstName);
        s.setGender(gender);
        s.setDateOfBirth(dob);
        s.setPasswordHash(pwdHash);
        s.setCourse(course);
        studentRepository.save(s);
    }

    private Problem saveProblem(
            String code,
            String title,
            SubjectArea area,
            Difficulty difficulty,
            String desc,
            String inFmt,
            String outFmt,
            String constraints,
            int tlMs,
            int mlMb,
            Lecturer gv,
            List<TestCase> tcs
    ) {
        Problem p = new Problem();
        p.setProblemCode(code);
        p.setTitle(title);
        p.setSubjectArea(area);
        p.setDifficulty(difficulty);
        p.setDescription(desc);
        p.setInputFormat(inFmt);
        p.setOutputFormat(outFmt);
        p.setConstraintsInfo(constraints);
        p.setTimeLimitMs(tlMs);
        p.setMemoryLimitMb(mlMb);
        p.setStarterCodeC("#include <stdio.h>\n\nint main(void) {\n    // Viết lời giải C11 tại đây\n    return 0;\n}\n");
        p.setStarterCodeCpp("#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    // Viết lời giải C++17 tại đây\n    return 0;\n}\n");
        p.setCreatedBy(gv);
        p.replaceTestCases(tcs);
        return problemRepository.save(p);
    }
}
