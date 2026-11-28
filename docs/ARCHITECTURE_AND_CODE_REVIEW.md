# Báo Cáo Phân Tích Kiến Trúc, Database Schema & Code Review Chuyên Sâu

> **Dự án**: Hệ thống Luyện thi & Thi đấu Lập trình C/C++ theo chuẩn ICPC (Nhập Môn Lập Trình, Kỹ Thuật Lập Trình, Toán Rời Rạc, Cấu Trúc Dữ Liệu & Giải Thuật)  
> **Đối tượng đánh giá**: Nhánh `master` (commit `7c9797b`)  
> **Nhánh khắc phục**: `arena/71b07d6f-thesis-software-engineering-lm` (đã loại bỏ hoàn toàn 100% yếu tố Trí tuệ nhân tạo & tái cấu trúc toàn diện sang C/C++ ICPC Online Judge)

---

## 1. Đọc Chi Tiết Cấu Trúc Backend Gốc & Các Module Chính (`master`)

Trên nhánh `master`, dự án gồm 6 thư mục gốc:
- `backend-service/`: Ứng dụng Spring Boot `3.4.1` (Java 21, Maven, Spring Data JPA + Native SQL, MariaDB, Spring AI OpenAI).
- `frontend-web-lecturer/`: Web quản trị cho Giảng viên (Vue 3 + Vite).
- `frontend-web-student/`: Web thi cho Sinh viên (Vue 3 + Vite).
- `script-sql-thesis/`: Tập hợp rời rạc các file truy vấn và dữ liệu mẫu SQL.
- `java-debug-coding/` & `vue-other-library-demo/`: Thư mục nháp thử nghiệm chứa cả file thực thi `.exe`, `.class`, `plantuml.jar`, ảnh `.jpg` đẩy thẳng lên Git.

### Phân tích các Package bên trong `backend-service` (`com.example.backend_service`)

| Package | Các class tiêu biểu | Vai trò hiện tại & Vấn đề cốt lõi |
|---|---|---|
| `controllers/` (21 class) | `StudentController`, `LecturerController`, `ExamController`, `MarkStudentController`, `MarkStudentJavaClassController`, `ExecuteJavaController`, `ExamSessionController`, `ChatController`, `ChatGPTController`, `SubmitCodeController`... | Nhận hầu hết payload qua `Map<String, Object>` không kiểm tra kiểu dữ liệu hay validation; trộn lẫn quy ước đặt tên URL (`snake_case`, `kebab-case`, `camelCase`); sử dụng sai HTTP Verb (`GET` để ghi/cập nhật DB); chứa nhiều controller rỗng hoặc bị comment bỏ dở (`SubmitCodeController`, `ChatGPTController`). |
| `services/` & `services/i_service/` (37 file) | `MarkStudentService` (848 dòng), `ExamService` (610 dòng), `MarkStudentServiceJavaClass`, `BankQuestionJavaCoreService`, `ExecuteJavaService`, `GeminiService`, `ChatGPTService`, `ExamSessionService`... | God-class ôm đồm cả truy vấn SQL, biên dịch code, chấm bài và quản lý giao dịch; lặp code gần như 100% giữa luồng thi lần đầu và luồng thi lại (`RetakeExam`); gọi chồng chéo JPA Entity với Native Query gây lệch trạng thái Hibernate Persistence Context. |
| `debugs/` (3 class) | `CompileJavaCodeByLectureID`, `ExecuteJavaCoreByStudentID`, `ExecuteJavaCoreResultQuestions` | Trái tim chấm code của hệ thống cũ nhưng **chỉ biên dịch/chạy Java** bằng `javax.tools.JavaCompiler` và `ProcessBuilder("java", ...)`, **không hề hỗ trợ C/C++ (`gcc`/`g++`)**, ghép nối chuỗi code sinh viên vào chung 1 class với hàm `main` của giảng viên và chạy trực tiếp trên OS thật không có sandbox hay timeout. |
| `models/` (16 class) | `Student`, `Lecturer`, `Course`, `Exam`, `BankQuestionJavaCore`, `BankTestCaseJavaCore`, `QuestionJavaCoreExam`, `BankTestJavaOop`, `ExamJavaOop`, `MarkStudent`, `DetailMarkStudent`, `ResultQuestionJavaCore`, `OutputDebugResultJavaCore`, `CodeSubmitJavaClass`, `DetailAnswerJavaClass`, `CodeStorageSave` | Hardcode tên ngôn ngữ `JavaCore` / `JavaOop` ngay trong tên bảng và tên class; toàn bộ quan hệ `@OneToMany` và `@ManyToMany` đều để `FetchType.EAGER`; vừa khai báo Lombok `@Getter/@Setter` vừa viết tay getter/setter trùng lặp. |
| `repositories/` (16 interface) | `StudentRepository`, `LecturerRepository`, `ExamRepository`, `MarkStudentRepository`, `ResultQuestionJavaCoreRepository`... | Khai báo sai kiểu khóa chính (`JpaRepository<Student, Long>` và `JpaRepository<Lecturer, Long>` trong khi `@Id` là `String`); lạm dụng `RIGHT JOIN` không cần thiết; hardcode tên schema `project_thesis_final.exam` ngay trong câu SQL. |
| `securities/` (2 class) | `CorsConfigurations`, `WebConfig` | **Hoàn toàn không có Spring Security, không có JWT hay Session Auth**. Mọi API đều mở công khai 100% không phân quyền. Đặt `@EnableWebMvc` làm tắt cơ chế auto-configuration mặc định của Spring Boot 3. |
| `data_init/` & `insert_data/` | `DataInitializer`, `JavaCoreInsertQuestion`, `JavaClassTestInsert`, `InsertCourse` | Chạy `ALTER TABLE ... CONVERT TO CHARACTER SET utf8mb4` mỗi lần khởi động ứng dụng để chữa cháy lỗi bảng do Hibernate tự sinh sai bảng mã. |
| `dto/`, `transactions_service/` | `ChatMessage`, `ChatRequest`, `ChatResponse`, `Choice`, `Message`, `CodeSubmitAndCodeMain`, `DebugJavaCoreSubmit` | Hầu hết DTO phục vụ chatbot AI nhưng không dùng hoặc lỗi xung đột constructor Lombok (`ChatRequest` vừa gắn `@AllArgsConstructor` vừa viết tay constructor 2 tham số gây lỗi biên dịch); `DebugJavaCoreSubmit` là class rỗng. |

---

## 2. Phân Tích Database Schema Từ `script-sql-thesis`

### 2.1. Hiện trạng bộ script SQL
1. **Không tồn tại bất kỳ câu lệnh `CREATE TABLE` (DDL) nào trong toàn bộ `script-sql-thesis/`**:
   - Dự án phụ thuộc hoàn toàn vào `spring.jpa.hibernate.ddl-auto: update` để Hibernate tự sinh bảng từ Java Entity, sau đó phải chạy thủ công theo `step-import.txt` gồm 8 bước rời rạc (`course.sql` -> `lecturer.sql` -> `utf-8.sql` -> `foreign-key.sql`...).
2. **Mâu thuẫn tên bảng/cột giữa các file SQL**:
   - `about-database.sql` và `mapping-query.sql` truy vấn bảng `lecture`, cột `lecture_id`, bảng `map_lecture_course` (thiếu chữ `r`), trong khi Entity mới đổi thành `lecturer`, `lecturer_id`, `map_lecturer_course`.
3. **Đứt gãy khóa ngoại (Broken Foreign Keys) và thiếu ràng buộc toàn vẹn**:
   - Bảng `mark_student` lưu cột rời `exam_id BIGINT` (`private Long examID;`) **không có Foreign Key** tới `exam(exam_id)` và **không có `UNIQUE(student_id, exam_id)`**, dẫn tới nguy cơ sinh bản ghi điểm trùng lặp và dữ liệu mồ côi.
   - Bảng `result_question_java_core` cũng lưu `question_java_core_exam_id BIGINT` rời rạc, buộc tác giả phải viết file vá thủ công `foreign-key.sql` để `ALTER TABLE ADD CONSTRAINT`.
   - Khi xóa một đề thi hoặc câu hỏi (`ExamService.deleteExam_By_ExamID`), code phải chạy vòng lặp `for` bắn hàng chục câu `DELETE FROM ... WHERE id = ?` thủ công qua `EntityManager`.
4. **Thiết kế sai lệch nghiêm trọng so với bài toán Lập trình thi đấu C/C++ (ICPC)**:
   - **Tách cứng theo môn Java**: Chia tách thành 2 nhánh bảng độc lập (`*_java_core` và `*_java_oop` / `*_java_class`), hoàn toàn không lưu ngôn ngữ lập trình (`C`, `CPP`), giới hạn thời gian (`time_limit_ms`), giới hạn bộ nhớ (`memory_limit_mb`), hay trạng thái chấm chuẩn ICPC (`AC`, `WA`, `TLE`, `MLE`, `RE`, `CE`).
   - **Kích thước cột Test Case quá nhỏ**: Trong `BankTestCaseJavaCore`, `inputTest` và `outputExpect` bị giới hạn cứng `nvarchar(50)`! Với các bài Kỹ thuật lập trình (ma trận), Toán rời rạc (đồ thị hàng nghìn cạnh) hay Giải thuật (mảng $10^5$ phần tử), chuỗi input vượt quá 50 ký tự ngay lập tức gây lỗi tràn dữ liệu SQL (`Data too long for column`).
   - **Không phân biệt Sample Test Case và Hidden Test Case**: Toàn bộ test case nằm chung và bị trả thẳng về trình duyệt sinh viên.
   - **Lưu thời gian bắt đầu thi trên bảng `student` (`student.date_time_start_exam`)**: Một sinh viên chỉ có duy nhất 1 cột `date_time_start_exam` cho mọi kỳ thi! Nếu sinh viên tham gia nhiều contest hoặc luyện tập song song, thời gian thi bị ghi đè lẫn nhau.
   - **Lưu nháp code sai khóa (`code_storage_save`)**: Chỉ khóa theo `(student_id, index_question_save)` mà **không có `exam_id`/`problem_id`**, khiến code nháp câu 1 của đề thi trước tràn sang câu 1 của đề thi sau.

---

## 3. Code Review Chi Tiết: Các Lỗi & Lỗ Hổng Nghiêm Trọng Nhất

### 🔴 Mức độ Nguy Kịch (Critical — Bảo mật & Gian lận điểm số)

1. **Lộ khóa API AI nhạy cảm ngay trong mã nguồn Git (Secret Leak)**:
   - `backend-service/src/main/resources/application.yaml`: Hardcode trực tiếp OpenAI API Key (`sk-proj-...`).
   - `GeminiService.java`: Hardcode trực tiếp Google Gemini API Key (`AIzaSy...`).
   - `frontend-web-student/.../QuestionJavaClassExam.vue` & `frontend-web-lecturer/.../GenTestCase.js`: Hardcode 2 Personal Access Token của Coze AI (`Bearer pat_...`) ngay trong bundle JavaScript phía trình duyệt!
2. **Thực thi mã từ xa không cô lập (Arbitrary Remote Code Execution & Server DoS)**:
   - Tại `ExecuteJavaCoreByStudentID.java` và `ExecuteJavaCoreResultQuestions.java`:
     - Nhận `studentID` từ URL ghép thẳng vào đường dẫn file `service_compiler/` + `studentID` mà không lọc ký tự `../` (**Path Traversal**).
     - Chạy `new ProcessBuilder("java", "-cp", path, mainClassName).start()` trực tiếp bằng quyền tiến trình Backend, **không có `waitFor(timeout)`**, **không giới hạn RAM**, **không giới hạn dung lượng stdout**. Chỉ cần 1 sinh viên nộp `while(true) System.out.println("A");` hoặc `Runtime.getRuntime().exec(...)`, toàn bộ server treo cứng hoặc tràn bộ nhớ `OutOfMemoryError`, thậm chí đọc được toàn bộ file cấu hình DB trên máy chủ.
3. **Lỗ hổng xác thực & chiếm quyền tài khoản hoàn toàn (Zero Authentication / Account Takeover)**:
   - `GET /api/student/studentID_password/{studentID}` và `GET /api/lecturer/lecturerID_password/{lecturerID}` trả về mã băm mật khẩu của bất kỳ sinh viên/giảng viên nào cho client tự so sánh ở trình duyệt!
   - `PATCH /api/student/updatePasswordStudent/{studentID}/{newPassword}` và `PATCH /api/lecturer/updatePasswordLecturer/{lecturerID}/{newPassword}` cho phép **bất kỳ ai không cần đăng nhập đổi mật khẩu của mọi giảng viên và sinh viên** chỉ bằng 1 request HTTP!
4. **Sinh viên tự chấm điểm 10/10 từ trình duyệt & Chấm bài bằng AI phía Client**:
   - Trong `QuestionJavaClassExam.vue` và `MarkStudentJavaClassController.java` (`POST /api/mark_student/post-mark-student-after-submit-exam-java-class`): Trình duyệt sinh viên gọi Coze AI chấm bài rồi tự gửi `"totalScore": ...` về Backend lưu thẳng vào DB không qua bất kỳ bước kiểm chứng nào! Sinh viên chỉ cần mở F12 gửi JSON `"totalScore": 10.0` là đạt điểm tuyệt đối.
   - Thậm chí hàm `checkTotalScore(totalScore)` ở `QuestionJavaClassExam.vue` dòng 424 viết nhầm `if (totalScore < 10) return 10;` khiến giao diện luôn hiển thị 10 điểm!
5. **Lộ toàn bộ đáp án Test Case & Mật khẩu đề thi cho sinh viên**:
   - `GET /api/bank_test_cases/get_test_case_by_question_java_core_exam_id/{id}` trả toàn bộ `inputTest` và `outputExpect` của mọi test case.
   - `GET /api/get_exam_by_course_id_student_id/{courseID}/{studentID}` trả luôn trường `passwordExam` về JSON phía trình duyệt sinh viên.

### 🟠 Mức độ Cao (High — Sai thuật toán chấm bài, hỏng tính năng đa người dùng & rò rỉ tài nguyên)

6. **Thuật toán chấm đúng/sai Test Case bị sai bản chất (`MarkStudentService.java` dòng 486–494)**:
   ```java
   for (Map<String, Object> objectMap : listMapOutputCode) {
       if (listTestCases.contains((String) objectMap.get("outputCodeStudent"))) {
           outputDebugJavaCoreID_To_Update_Pass.add(outputDebugJavaCoreID);
       }
   }
   ```
   - Thay vì đối chiếu `output[i]` với `expected[i]` của từng test case thứ `i`, hệ thống dùng `listTestCases.contains(...)`!
   - **Hệ quả**: Giả sử bài kiểm tra số nguyên tố có 3 test với đáp án lần lượt là `["1", "0", "1"]`. Nếu sinh viên viết hàm luôn in ra `"1"` cho mọi trường hợp (`["1", "1", "1"]`), vì `"1"` nằm trong `listTestCases`, cả 3 test đều được đánh dấu **PASS 100%**!
   - Ngoài ra, nếu sinh viên in thêm 1 dòng debug `printf`/`println` phụ, số dòng stdout lệch với `sizeTestCases` khiến hệ thống ném `Exception("List test cases is not match...")` làm nổ toàn bộ giao dịch nộp bài (HTTP 500).
7. **Chỉ ĐÚNG 1 SINH VIÊN duy nhất trong toàn trường vào thi được cùng lúc (`StudentService.java` dòng 142–155)**:
   - Hàm `accessToExam_By_StudentID_ExamID` gọi `findStudent_Access_Exam_By_ExamID(examID)` (truy vấn `SELECT * FROM student_access_exam WHERE exam_id = :examID` không lọc `student_id`).
   - Khi Sinh viên A vào phòng thi, bảng `student_access_exam` có 1 dòng. Khi Sinh viên B bấm vào thi cùng đề đó, `studentAccessFound.isEmpty()` trả về `false` -> hàm trả về `null` chặn không cho Sinh viên B vào thi! Nếu bằng cách nào đó có 2 dòng trong bảng, `StudentRepository.findStudent_Access_Exam_By_ExamID` khai báo kiểu trả về đơn `Map<String, Object>` sẽ ném `IncorrectResultSizeDataAccessException` gây sập API!
8. **Biên dịch và thực thi code sinh viên 2 lần liên tiếp mỗi câu (`MarkStudentService.java` dòng 154 & 164)**:
   - Gọi `.getResultOutputCodeJava_From_CodeSubmitAndCodeMain()` một lần trong điều kiện `if (!...isEmpty())` và gọi lại lần thứ hai ngay trong vòng lặp `for (...)`, nhân đôi thời gian chờ và tải CPU một cách vô nghĩa.
9. **Rò rỉ luồng vô hạn (Thread Leak) trong `ExamSessionController.java`**:
   - Mỗi lần gọi `POST /api/session/create-session-time`, controller đăng ký thêm một tác vụ `scheduler.scheduleAtFixedRate(..., 0, 1, TimeUnit.SECONDS)` trên `ScheduledExecutorService` **không bao giờ hủy (`cancel`)**, đồng thời thao tác trực tiếp trên `ArrayList` không đồng bộ trong `HttpSession` gây `ConcurrentModificationException` và giảm giây nhanh gấp $N$ lần.
10. **Hàng loạt lỗi JPA/Hibernate N+1 & Cartesian Product**:
    - Đặt `FetchType.EAGER` trên tất cả danh sách `@OneToMany` và `@ManyToMany` ở mọi Entity (`Course`, `Exam`, `Student`, `MarkStudent`, `DetailMarkStudent`...), khiến một truy vấn lấy thông tin sinh viên kéo theo toàn bộ lịch sử bài làm của cả khóa học vào RAM.

---

## 4. Đề Xuất & Kiến Trúc Khắc Phục Đã Triển Khai Trên Nhánh Mới

Để đáp ứng đúng mục tiêu **Web Luyện thi & Thi đấu Lập trình C/C++ theo chuẩn ICPC** (cho 4 học phần: *Nhập Môn Lập Trình*, *Kỹ Thuật Lập Trình*, *Toán Rời Rạc*, *Cấu Trúc Dữ Liệu & Giải Thuật*) và **loại bỏ 100% yếu tố Trí tuệ nhân tạo**, nhánh khắc phục được thiết kế lại từ gốc theo kiến trúc chuẩn:

### 4.1. Loại bỏ triệt để 100% thành phần AI & Rác mã nguồn
- Xóa bỏ hoàn toàn `spring-ai-bom`, `spring-ai-openai-spring-boot-starter`, `ChatController`, `ChatGPTController`, `ChatGPTService`, `GeminiService`, các DTO chat ở Backend.
- Xóa bỏ hoàn toàn `GenTestCase.js`, tích hợp Coze AI sinh test case ở `frontend-web-lecturer` và tích hợp Coze AI chấm bài ở `frontend-web-student`.
- Xóa bỏ toàn bộ API key hardcode (`sk-proj-...`, `AIzaSy...`, `pat_...`) và thư mục nháp chứa file nhị phân `java-debug-coding/`, `vue-other-library-demo/`.

### 4.2. Chuẩn hóa Database Schema cho Online Judge C/C++ (`script-sql-thesis/`)
- Cung cấp đầy đủ bộ 3 script SQL chuẩn UTF-8 (`utf8mb4_unicode_ci`):
  1. `01_schema.sql`: Định nghĩa đầy đủ `CREATE TABLE`, khóa chính, khóa ngoại tường minh, `UNIQUE` constraints và Indexes cho 11 bảng chuẩn Online Judge (`lecturers`, `courses`, `course_lecturers`, `students`, `problems`, `test_cases`, `contests`, `contest_problems`, `contest_participants`, `submissions`, `submission_test_results`, `code_drafts`).
  2. `02_seed_data.sql`: Bộ dữ liệu mẫu chuẩn cho 4 môn (*Nhập môn lập trình*, *Kỹ thuật lập trình*, *Toán rời rạc*, *Cấu trúc dữ liệu & Giải thuật*) với 8 bài toán C/C++ kinh điển (có cả Sample Test & Hidden Test) và mật khẩu băm **BCrypt**.
  3. `03_icpc_queries.sql`: Các truy vấn thống kê và tính bảng xếp hạng ICPC.

### 4.3. Trình Chấm C/C++ Chuẩn ICPC (`CppJudgeEngine`)
- Hỗ trợ biên dịch và chấm tự động 2 ngôn ngữ chuẩn thi đấu:
  - **C11**: `gcc -std=c11 -O2 -pipe -lm main.c -o main`
  - **C++17**: `g++ -std=c++17 -O2 -pipe main.cpp -o main`
- Chấm từng bộ kiểm thử độc lập qua luồng chuẩn **`stdin` -> `stdout`** (mỗi test case chạy một tiến trình riêng biệt trong thư mục tạm cô lập `Files.createTempDirectory`, tự dọn dẹp trong `finally`).
- Kiểm soát tài nguyên nghiêm ngặt:
  - Giới hạn số tiến trình chấm đồng thời bằng `Semaphore` (chống quá tải CPU/Fork-bomb).
  - Giới hạn thời gian thực thi từng test case bằng `process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS)` -> quá hạn hủy toàn bộ cây tiến trình (`destroyForcibly`) và trả về **`TLE` (Time Limit Exceeded)**.
  - Giới hạn bộ nhớ ảo trên Linux qua `ulimit -v` và giới hạn kích thước output (`maxOutputBytes`) -> trả về **`MLE` / `OLE` / `RE`**.
  - Chuẩn hóa so sánh output chuẩn ICPC (bỏ khoảng trắng thừa cuối dòng và dòng trống cuối file, đối chiếu chính xác theo thứ tự từng test case).
- Trả về đầy đủ hệ thống Verdict chuẩn ICPC: **`AC`** (*Accepted*), **`WA`** (*Wrong Answer*), **`TLE`** (*Time Limit Exceeded*), **`MLE`** (*Memory Limit Exceeded*), **`OLE`** (*Output Limit Exceeded*), **`RE`** (*Runtime Error*), **`CE`** (*Compilation Error*).

### 4.4. Cơ Chế Tính Điểm & Xếp Hạng Thuần ICPC 100% (`ScoreboardService`)
- Một bài toán chỉ được tính là **Solved (`AC`)** khi vượt qua **100% toàn bộ bộ kiểm thử** (cả Sample và Hidden).
- Thứ hạng sinh viên trên **Bảng Xếp Hạng (ICPC Scoreboard)** được sắp xếp theo đúng luật ICPC quốc tế:
  1. **Số bài giải được (`solvedCount`)** giảm dần.
  2. **Tổng thời gian phạt (`totalPenaltyMinutes`)** tăng dần:
     $$\text{Penalty}(\text{Bài } P) = \text{Phút giải được lần đầu tiên} + 20 \times (\text{Số lần nộp sai trước khi AC, không tính lỗi biên dịch CE})$$
     *(Các bài chưa `AC` không cộng thời gian phạt vào tổng Penalty chung; hiển thị số lần thử `-k` trên bảng xếp hạng).*
  3. Ghi nhận huy hiệu **First to Solve** cho sinh viên giải đúng đầu tiên ở mỗi bài.

### 4.5. Bảo Mật, Xác Thực & Chuẩn Hóa RESTful API + 2 Giao Diện Vue 3
- Tích hợp **Spring Security + Stateless JWT (HS256) + BCrypt**:
  - Phân quyền rõ ràng `ROLE_LECTURER` và `ROLE_STUDENT` ngay tại tầng Filter & Service.
  - Tuyệt đối không trả `passwordHash`, `accessPasswordHash` hay nội dung `Hidden Test Cases` về cho phía sinh viên.
- Nâng cấp đồng bộ cả 2 ứng dụng **`frontend-web-lecturer`** và **`frontend-web-student`** sang giao diện C/C++ ICPC hiện đại (tích hợp `@codemirror/lang-cpp` cho soạn thảo C11/C++17, chạy thử Custom Input, nộp bài chấm tự động và xem Bảng xếp hạng ICPC trực tiếp).
