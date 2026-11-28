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

## 3. Triển Khai Nhanh Bằng Docker Compose Trên Linux / Ubuntu 26.04 LTS (Khuyến nghị)

Hệ thống được đóng gói sẵn thành **3 cụm dịch vụ (4 containers)** trong `docker-compose.yml` và điều khiển thông qua script `build-containers.sh`:

| Cụm dịch vụ | Container | Image / Nền tảng | Cổng mặc định | Vai trò |
|---|---|---|---|---|
| **1. Database** | `icpc-mariadb` | `mariadb:11.4` | `3306` | Lưu trữ CSDL `utf8mb4` (khởi tạo trống để JPA tự động ánh xạ bảng & nạp mẫu nhanh) |
| **2. Spring + Judge** | `icpc-backend` | `eclipse-temurin:21-jre-noble` + `gcc`/`g++` | `8080` | REST API + `DataInitializer` (JPA Auto-Seed khi bảng rỗng) + Máy chấm C11/C++17 |
| **3A. Web Giảng viên** | `icpc-web-lecturer` | `nginx:1.27-alpine` (build từ `node:22-alpine`) | `5173` | SPA Cổng Giảng Viên + Reverse Proxy `/api/*` sang `backend:8080` |
| **3B. Web Sinh viên** | `icpc-web-student` | `nginx:1.27-alpine` (build từ `node:22-alpine`) | `5174` | SPA Cổng Thi Sinh Viên + Reverse Proxy `/api/*` sang `backend:8080` |

### Các lệnh vận hành trên Ubuntu 26.04 LTS
```bash
chmod +x build-containers.sh

./build-containers.sh up        # Build image và khởi chạy cả 4 container (MariaDB + Spring + 2 Vue)
./build-containers.sh ps        # Xem trạng thái & healthcheck của các container
./build-containers.sh logs      # Xem log trực tiếp của Spring Boot (hoặc: ./build-containers.sh logs all)
./build-containers.sh down      # Dừng toàn bộ container, giữ nguyên dữ liệu MariaDB
./build-containers.sh clean     # Dừng và xóa sạch cả dữ liệu volume DB + ảnh build cục bộ
```

Sau khi `./build-containers.sh up` báo hoàn tất:
- **Cổng Giảng Viên**: `http://localhost:5173`
- **Cổng Sinh Viên**: `http://localhost:5174`
- **Spring Boot Health**: `http://localhost:8080/api/v1/health`

---

## 4. Hướng Dẫn Chạy Thủ Công Trên Máy Cục Bộ (Không dùng Docker)

### Yêu cầu môi trường
- **JDK 21+** và **Maven 3.9+** (hoặc dùng `./mvnw`)
- **Trình biên dịch `gcc` và `g++`** cài sẵn trên máy chủ chấm (Linux / WSL2 / macOS / MinGW-w64)
- **MariaDB 10.6+ / MySQL 8.0+** (hoặc chạy nhanh với cấu hình H2 in-memory profile `dev`)
- **Node.js 20+** & **npm**

### Bước 1: Chạy Backend (`backend-service` — cổng `8080`, tự động tạo bảng & nạp mẫu bằng JPA)
Sao chép tệp cấu hình môi trường từ `backend-service/.env.example`, thiết lập `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_SEED_ENABLED=true`, `APP_SEED_DEFAULT_PASSWORD=123456`, sau đó chạy:
```bash
cd backend-service
./mvnw spring-boot:run
```
Khi CSDL chưa có bản ghi nào (`lecturers.count() == 0`), lớp `DataInitializer` (`@EventListener(ApplicationReadyEvent.class)`) sẽ tự động chuyển chuẩn `utf8mb4`, băm BCrypt mật khẩu đúng 1 lần duy nhất và nạp nhanh toàn bộ 4 Giảng viên, 4 Lớp học phần, 16 Sinh viên, 8 Bài tập C/C++, 4 Kỳ thi và 5 Bài nộp mẫu vào SQL qua `saveAll(...)` kết hợp JDBC Batching (`useBulkStmts=true`).
*(Các tệp trong `script-sql-thesis/` vẫn được giữ sẵn cho mục đích tham chiếu DDL và truy vấn thống kê ICPC).*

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

## 5. Tài Khoản Mẫu (Mật khẩu mặc định được băm `BCrypt`)

| Vai trò | Mã đăng nhập | Mật khẩu | Ghi chú |
|---|---|---|---|
| **Giảng viên** | `GV1120009` | `123456` | Phụ trách lớp Nhập Môn Lập Trình (`IT101-K20A`) & CTDL-GT (`IT202-K20A`) |
| **Giảng viên** | `GV1120013` | `123456` | Phụ trách lớp Toán Rời Rạc & Lý Thuyết Đồ Thị (`IT201-K20A`) |
| **Giảng viên** | `GV1120050` | `123456` | Phụ trách lớp Kỹ Thuật Lập Trình C/C++ (`IT102-K20B`) |
| **Sinh viên** | `22662381` | `123456` | Sinh viên lớp `DHKTPM20A` (Nhập Môn Lập Trình) |
| **Sinh viên** | `23652091` | `123456` | Sinh viên lớp `DHKTPM20ATT` (Cấu Trúc Dữ Liệu & Giải Thuật) |
| **Mật khẩu phòng thi mẫu** | — | `ICPC2026` | Áp dụng cho Contest #2 (ICPC Contest Giữa Kỳ CTDL-GT) |
