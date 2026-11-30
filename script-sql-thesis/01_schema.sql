-- =============================================================================
-- HỆ THỐNG LUYỆN THI & THI ĐẤU LẬP TRÌNH C/C++ CHUẨN ICPC
-- File: 01_schema.sql (DDL Khởi tạo Database & Ràng buộc toàn vẹn)
-- Hỗ trợ: MariaDB 10.6+ / MySQL 8.0+
-- =============================================================================

CREATE DATABASE IF NOT EXISTS icpc_oj_lms
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE icpc_oj_lms;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS code_drafts;
DROP TABLE IF EXISTS submission_test_results;
DROP TABLE IF EXISTS submissions;
DROP TABLE IF EXISTS contest_participants;
DROP TABLE IF EXISTS contest_problems;
DROP TABLE IF EXISTS contests;
DROP TABLE IF EXISTS test_cases;
DROP TABLE IF EXISTS problems;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS course_lecturers;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS lecturers;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Giảng viên
CREATE TABLE lecturers (
    lecturer_id   VARCHAR(20)  NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100) NOT NULL,
    phone_number  VARCHAR(30)  NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (lecturer_id),
    CONSTRAINT uq_lecturers_email UNIQUE (email),
    CONSTRAINT uq_lecturers_phone UNIQUE (phone_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Lớp học phần (Nhập môn lập trình, Kỹ thuật lập trình, Toán rời rạc, Giải thuật)
CREATE TABLE courses (
    course_id    BIGINT       NOT NULL AUTO_INCREMENT,
    course_code  VARCHAR(30)  NOT NULL,
    class_name   VARCHAR(30)  NOT NULL,
    course_name  VARCHAR(120) NOT NULL,
    subject_area VARCHAR(30)  NOT NULL COMMENT 'INTRO_PROG | PROG_TECH | DISCRETE_MATH | DSA',
    semester     INT          NOT NULL,
    start_year   INT          NOT NULL,
    end_year     INT          NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (course_id),
    CONSTRAINT uq_courses_code UNIQUE (course_code),
    CONSTRAINT chk_courses_semester CHECK (semester IN (1, 2, 3)),
    CONSTRAINT chk_courses_years CHECK (end_year = start_year + 1),
    CONSTRAINT chk_courses_subject CHECK (subject_area IN ('INTRO_PROG', 'PROG_TECH', 'DISCRETE_MATH', 'DSA'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Phân công Giảng viên - Lớp học phần (N-N)
CREATE TABLE course_lecturers (
    course_id   BIGINT      NOT NULL,
    lecturer_id VARCHAR(20) NOT NULL,
    PRIMARY KEY (course_id, lecturer_id),
    CONSTRAINT fk_cl_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    CONSTRAINT fk_cl_lecturer FOREIGN KEY (lecturer_id) REFERENCES lecturers (lecturer_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Sinh viên
CREATE TABLE students (
    student_id    VARCHAR(20)  NOT NULL,
    last_name     VARCHAR(80)  NOT NULL,
    first_name    VARCHAR(40)  NOT NULL,
    gender        VARCHAR(10)  NOT NULL DEFAULT 'MALE',
    date_of_birth DATE         NULL,
    password_hash VARCHAR(255) NOT NULL,
    course_id     BIGINT       NOT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (student_id),
    INDEX idx_students_course (course_id),
    CONSTRAINT fk_students_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Ngân hàng bài tập lập trình thi đấu C/C++
CREATE TABLE problems (
    problem_id       BIGINT       NOT NULL AUTO_INCREMENT,
    problem_code     VARCHAR(30)  NOT NULL,
    title            VARCHAR(150) NOT NULL,
    subject_area     VARCHAR(30)  NOT NULL COMMENT 'INTRO_PROG | PROG_TECH | DISCRETE_MATH | DSA',
    difficulty       VARCHAR(20)  NOT NULL COMMENT 'EASY | MEDIUM | HARD',
    description      LONGTEXT     NOT NULL,
    input_format     TEXT         NOT NULL,
    output_format    TEXT         NOT NULL,
    constraints_info TEXT         NULL,
    time_limit_ms    INT          NOT NULL DEFAULT 1000,
    memory_limit_mb  INT          NOT NULL DEFAULT 256,
    starter_code_c   LONGTEXT     NULL,
    starter_code_cpp LONGTEXT     NULL,
    created_by       VARCHAR(20)  NULL,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (problem_id),
    CONSTRAINT uq_problems_code UNIQUE (problem_code),
    INDEX idx_problems_subject_diff (subject_area, difficulty),
    CONSTRAINT chk_problems_subject CHECK (subject_area IN ('INTRO_PROG', 'PROG_TECH', 'DISCRETE_MATH', 'DSA')),
    CONSTRAINT chk_problems_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_problems_limits CHECK (time_limit_ms BETWEEN 100 AND 15000 AND memory_limit_mb BETWEEN 16 AND 1024),
    CONSTRAINT fk_problems_lecturer FOREIGN KEY (created_by) REFERENCES lecturers (lecturer_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bộ kiểm thử (Sample Test Cases công khai & Hidden Test Cases ẩn)
CREATE TABLE test_cases (
    test_case_id    BIGINT   NOT NULL AUTO_INCREMENT,
    problem_id      BIGINT   NOT NULL,
    order_index     INT      NOT NULL DEFAULT 1,
    stdin_data      LONGTEXT NOT NULL,
    expected_output LONGTEXT NOT NULL,
    is_sample       BOOLEAN  NOT NULL DEFAULT FALSE,
    explanation     TEXT     NULL,
    PRIMARY KEY (test_case_id),
    INDEX idx_test_cases_problem_order (problem_id, order_index),
    CONSTRAINT fk_test_cases_problem FOREIGN KEY (problem_id) REFERENCES problems (problem_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Kỳ thi / Contest luyện tập chuẩn ICPC
CREATE TABLE contests (
    contest_id           BIGINT       NOT NULL AUTO_INCREMENT,
    course_id            BIGINT       NOT NULL,
    title                VARCHAR(150) NOT NULL,
    contest_type         VARCHAR(30)  NOT NULL COMMENT 'PRACTICE | CONTEST | MIDTERM | FINAL',
    start_time           DATETIME     NOT NULL,
    end_time             DATETIME     NOT NULL,
    duration_minutes     INT          NOT NULL,
    access_password_hash VARCHAR(255) NULL,
    penalty_minutes      INT          NOT NULL DEFAULT 20,
    allow_c              BOOLEAN      NOT NULL DEFAULT TRUE,
    allow_cpp            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by           VARCHAR(20)  NULL,
    created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (contest_id),
    INDEX idx_contests_course_time (course_id, start_time, end_time),
    CONSTRAINT chk_contests_time CHECK (end_time > start_time AND duration_minutes > 0),
    CONSTRAINT fk_contests_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    CONSTRAINT fk_contests_lecturer FOREIGN KEY (created_by) REFERENCES lecturers (lecturer_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Danh sách bài trong Contest (gán nhãn A, B, C, D...)
CREATE TABLE contest_problems (
    contest_problem_id BIGINT      NOT NULL AUTO_INCREMENT,
    contest_id         BIGINT      NOT NULL,
    problem_id         BIGINT      NOT NULL,
    problem_label      VARCHAR(10) NOT NULL,
    order_index        INT         NOT NULL DEFAULT 1,
    PRIMARY KEY (contest_problem_id),
    CONSTRAINT uq_cp_contest_problem UNIQUE (contest_id, problem_id),
    CONSTRAINT uq_cp_contest_label UNIQUE (contest_id, problem_label),
    CONSTRAINT fk_cp_contest FOREIGN KEY (contest_id) REFERENCES contests (contest_id) ON DELETE CASCADE,
    CONSTRAINT fk_cp_problem FOREIGN KEY (problem_id) REFERENCES problems (problem_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Phiên tham gia Contest của từng sinh viên (hỗ trợ đa sinh viên thi đồng thời)
CREATE TABLE contest_participants (
    participant_id BIGINT      NOT NULL AUTO_INCREMENT,
    contest_id     BIGINT      NOT NULL,
    student_id     VARCHAR(20) NOT NULL,
    joined_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at    DATETIME    NULL,
    PRIMARY KEY (participant_id),
    CONSTRAINT uq_participant_contest_student UNIQUE (contest_id, student_id),
    CONSTRAINT fk_part_contest FOREIGN KEY (contest_id) REFERENCES contests (contest_id) ON DELETE CASCADE,
    CONSTRAINT fk_part_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Lịch sử bài nộp C/C++ (Submissions)
CREATE TABLE submissions (
    submission_id     BIGINT      NOT NULL AUTO_INCREMENT,
    contest_id        BIGINT      NOT NULL,
    problem_id        BIGINT      NOT NULL,
    student_id        VARCHAR(20) NOT NULL,
    language          VARCHAR(10) NOT NULL COMMENT 'C | CPP',
    source_code       LONGTEXT    NOT NULL,
    verdict           VARCHAR(20) NOT NULL COMMENT 'PENDING | RUNNING | AC | WA | TLE | MLE | OLE | RE | CE | IE',
    passed_test_count INT         NOT NULL DEFAULT 0,
    total_test_count  INT         NOT NULL DEFAULT 0,
    execution_time_ms INT         NOT NULL DEFAULT 0,
    memory_kb         INT         NOT NULL DEFAULT 0,
    compile_message   TEXT        NULL,
    submitted_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (submission_id),
    INDEX idx_submissions_contest_student (contest_id, student_id, submitted_at),
    INDEX idx_submissions_scoreboard (contest_id, problem_id, verdict, submitted_at),
    CONSTRAINT chk_submissions_lang CHECK (language IN ('C', 'CPP')),
    CONSTRAINT fk_sub_contest FOREIGN KEY (contest_id) REFERENCES contests (contest_id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_problem FOREIGN KEY (problem_id) REFERENCES problems (problem_id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Chi tiết kết quả từng Test Case của mỗi lần nộp
CREATE TABLE submission_test_results (
    result_id             BIGINT      NOT NULL AUTO_INCREMENT,
    submission_id         BIGINT      NOT NULL,
    test_case_id          BIGINT      NOT NULL,
    order_index           INT         NOT NULL,
    verdict               VARCHAR(20) NOT NULL,
    execution_time_ms     INT         NOT NULL DEFAULT 0,
    actual_output_preview TEXT        NULL,
    PRIMARY KEY (result_id),
    INDEX idx_str_submission (submission_id, order_index),
    CONSTRAINT fk_str_submission FOREIGN KEY (submission_id) REFERENCES submissions (submission_id) ON DELETE CASCADE,
    CONSTRAINT fk_str_testcase FOREIGN KEY (test_case_id) REFERENCES test_cases (test_case_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Bản nháp mã nguồn đang làm dở của sinh viên theo từng bài & ngôn ngữ
CREATE TABLE code_drafts (
    draft_id    BIGINT      NOT NULL AUTO_INCREMENT,
    student_id  VARCHAR(20) NOT NULL,
    contest_id  BIGINT      NOT NULL,
    problem_id  BIGINT      NOT NULL,
    language    VARCHAR(10) NOT NULL,
    source_code LONGTEXT    NOT NULL,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (draft_id),
    CONSTRAINT uq_draft_key UNIQUE (student_id, contest_id, problem_id, language),
    CONSTRAINT fk_draft_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    CONSTRAINT fk_draft_contest FOREIGN KEY (contest_id) REFERENCES contests (contest_id) ON DELETE CASCADE,
    CONSTRAINT fk_draft_problem FOREIGN KEY (problem_id) REFERENCES problems (problem_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
