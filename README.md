# Hệ Thống Luyện Thi & Thi Đấu Lập Trình C/C++ Chuẩn ICPC (Online Judge LMS)

Nền tảng Web hỗ trợ **Giảng viên** và **Sinh viên** tổ chức luyện tập, kiểm tra thực hành và thi đấu lập trình **C11 / C++17** tự động chấm theo bộ kiểm thử (`stdin` / `stdout`) áp dụng **100% quy tắc ICPC thuần**, phục vụ 4 nhóm học phần cốt lõi:

1. **Nhập Môn Lập Trình** (`INTRO_PROG`)
2. **Kỹ Thuật Lập Trình** (`PROG_TECH`)
3. **Toán Rời Rạc** (`DISCRETE_MATH`)
4. **Cấu Trúc Dữ Liệu & Giải Thuật** (`DSA`)

> **Lưu ý kiến trúc**: Toàn bộ các phụ thuộc Trí tuệ Nhân tạo (`Spring AI`, OpenAI, Gemini, Coze AI), khóa bí mật lộ lọt và cơ chế chấm Java cũ đã được **gỡ bỏ triệt để 100%**. Chi tiết phân tích kiến trúc cũ, sơ đồ CSDL, lỗ hổng bảo mật và giải pháp khắc phục nằm tại [`docs/ARCHITECTURE_AND_CODE_REVIEW.md`](docs/ARCHITECTURE_AND_CODE_REVIEW.md).

---

## 1. Cấu Trúc Thư Mục Dự Án

```text
thesis-software-engineering-lms-source-code/
├── backend-service/                 # Spring Boot 3.4.1 (Java 21) REST API + C/C++ ICPC Judge Engine
├── script-sql-thesis/               # Bộ kịch bản MariaDB/MySQL chuẩn hóa (Schema, Seed, ICPC Queries)
│   ├── 01_schema.sql                # DDL khởi tạo 12 bảng chuẩn hóa 3NF + Indexes + Foreign Keys
│   ├── 02_seed_data.sql             # Dữ liệu mẫu 4 học phần, bài tập C/C++, test cases & contests
│   └── 03_icpc_queries.sql          # Truy vấn Bảng xếp hạng ICPC, First-to-Solve & thống kê Verdict
├── frontend-web-lecturer/           # Cổng Giảng Viên (Vue 3 + Vite + CodeMirror 6 @codemirror/lang-cpp)
├── frontend-web-student/            # Cổng Thi Đấu Sinh Viên (Vue 3 + Vite + CodeMirror 6 @codemirror/lang-cpp)
└── docs/
    └── ARCHITECTURE_AND_CODE_REVIEW.md  # Báo cáo Phân tích Kiến trúc, CSDL & Code Review toàn diện
```

---

## 2. Cơ Chế Chấm Thi & Xếp Hạng Chuẩn ICPC Thuần (`Pure ICPC`)

- **Trình biên dịch hỗ trợ**:
  - **C11**: `gcc -std=c11 -O2 -pipe main.c -lm -o main`
  - **C++17**: `g++ -std=c++17 -O2 -pipe main.cpp -o main`
- **Cô lập tiến trình chấm (`CppJudgeEngine`)**:
  - Mỗi lượt chấm sử dụng thư mục tạm độc lập (`oj-cpp-judge-*`) và tự động dọn sạch trong khối `finally`.
  - Giới hạn đồng thời qua `Semaphore`, kiểm soát thời gian thực thi bằng `Process.waitFor(timeout, TimeUnit.MILLISECONDS)` kèm hủy toàn bộ cây tiến trình con (`descendants().destroyForcibly()`), giới hạn bộ nhớ ảo và kích thước đầu ra (`ulimit -v`, `ulimit -f`, stream cap).
- **So khớp kết quả chuẩn ICPC (`OutputComparator`)**:
  - Bỏ khoảng trắng thừa cuối mỗi dòng và dòng trống cuối tệp, so khớp chính xác từng dòng kết quả.
- **Tập trạng thái kết quả (`Verdict`)**:
  - `AC` (*Accepted* — vượt qua 100% Sample + Hidden Test Cases)
  - `WA` (*Wrong Answer*)
  - `TLE` (*Time Limit Exceeded*)
  - `MLE` (*Memory Limit Exceeded*)
  - `OLE` (*Output Limit Exceeded*)
  - `RE` (*Runtime Error*)
  - `CE` (*Compilation Error* — **không** cộng phạt theo luật ICPC)
- **Xếp hạng Bảng điểm (`ScoreboardService`)**:
  1. Ưu tiên tổng số bài đạt `AC` giảm dần (`solvedCount DESC`).
  2. Nếu bằng số bài giải được, ưu tiên tổng thời gian phạt tăng dần (`totalPenaltyMinutes ASC`), trong đó `Penalty(bài AC) = phút nộp AC đầu tiên + 20 × (số lần nộp lỗi WA/TLE/MLE/RE trước khi AC)`.
  3. Ghi nhận huy hiệu **First to Solve** cho sinh viên giải đúng đầu tiên mỗi bài.

---

## 3. Hướng Dẫn Khởi Chạy Hệ Thống

### Yêu cầu môi trường
- **JDK 21+** và **Maven 3.9+** (hoặc dùng `./mvnw`)
- **Trình biên dịch `gcc` và `g++`** cài sẵn trên máy chủ chấm (Linux / WSL2 / macOS / MinGW-w64)
- **MariaDB 10.6+ / MySQL 8.0+** (hoặc chạy nhanh với cấu hình H2 in-memory profile `dev`)
- **Node.js 20+** & **npm**

### Bước 1: Khởi tạo Cơ sở dữ liệu MariaDB
```bash
mysql -u root -p < script-sql-thesis/01_schema.sql
mysql -u root -p < script-sql-thesis/02_seed_data.sql
```

### Bước 2: Chạy Backend (`backend-service` — cổng `8080`)
Sao chép tệp cấu hình môi trường từ `backend-service/.env.example`, thiết lập `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_JWT_SECRET`, sau đó chạy:
```bash
cd backend-service
./mvnw spring-boot:run
```
*(Nếu muốn chạy thử nhanh không cần cài đặt MariaDB, sử dụng profile `dev` tự động nạp dữ liệu mẫu qua `DataSeeder`: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`)*

### Bước 3: Chạy Cổng Giảng Viên (`frontend-web-lecturer` — cổng `5173`)
```bash
cd frontend-web-lecturer
npm install
npm run dev
```

### Bước 4: Chạy Cổng Thi Đấu Sinh Viên (`frontend-web-student` — cổng `5174`)
```bash
cd frontend-web-student
npm install
npm run dev
```

---

## 4. Tài Khoản Mẫu (Mật khẩu mặc định được băm `BCrypt`)

| Vai trò | Mã đăng nhập | Mật khẩu | Ghi chú |
|---|---|---|---|
| **Giảng viên** | `GV1120009` | `123456` | Phụ trách các lớp Nhập Môn Lập Trình & Kỹ Thuật Lập Trình |
| **Giảng viên** | `GV1120015` | `123456` | Phụ trách các lớp Toán Rời Rạc & CTDL-GT |
| **Sinh viên** | `22662381` | `123456` | Sinh viên lớp `DHKTPM20A` (NMLT & KTLT) |
| **Sinh viên** | `23652091` | `123456` | Sinh viên lớp `DHHTTT20A` (Toán Rời Rạc & CTDL-GT) |
| **Mật khẩu phòng thi mẫu** | — | `ICPC2026` | Áp dụng cho Contest Kiểm Tra Thực Hành NMLT |
