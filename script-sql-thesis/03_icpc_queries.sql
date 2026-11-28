-- =============================================================================
-- HỆ THỐNG LUYỆN THI & THI ĐẤU LẬP TRÌNH C/C++ CHUẨN ICPC
-- File: 03_icpc_queries.sql (Truy vấn mẫu Bảng Xếp Hạng ICPC & Thống kê Verdict)
-- =============================================================================

USE icpc_oj_lms;

-- 1. Truy vấn Bảng Xếp Hạng ICPC (ICPC Standings) cho một Contest cụ thể (ví dụ contest_id = 1)
-- Luật ICPC:
--   - Chỉ tính bài có ít nhất 1 lần nộp đạt verdict = 'AC'.
--   - Thời gian giải bài = TIMESTAMPDIFF(MINUTE, mốc_bắt_đầu, thời_điểm_AC_đầu_tiên).
--   - Phạt sai = penalty_minutes (20 phút) * số lần nộp sai trước lần AC đầu tiên (không phạt lỗi CE).
--   - Sắp xếp: solved_count GIẢM DẦN, total_penalty TĂNG DẦN, last_ac_time TĂNG DẦN.
WITH first_ac AS (
    SELECT
        s.contest_id,
        s.student_id,
        s.problem_id,
        MIN(s.submitted_at) AS first_ac_time
    FROM submissions s
    WHERE s.contest_id = 1
      AND s.verdict = 'AC'
    GROUP BY s.contest_id, s.student_id, s.problem_id
),
problem_scores AS (
    SELECT
        fa.contest_id,
        fa.student_id,
        fa.problem_id,
        fa.first_ac_time,
        GREATEST(0, TIMESTAMPDIFF(MINUTE, COALESCE(cp.joined_at, c.start_time), fa.first_ac_time)) AS ac_minute,
        (
            SELECT COUNT(*)
            FROM submissions w
            WHERE w.contest_id = fa.contest_id
              AND w.student_id = fa.student_id
              AND w.problem_id = fa.problem_id
              AND w.submitted_at < fa.first_ac_time
              AND w.verdict NOT IN ('AC', 'CE', 'PENDING', 'RUNNING')
        ) AS wrong_before_ac,
        c.penalty_minutes
    FROM first_ac fa
    JOIN contests c ON c.contest_id = fa.contest_id
    LEFT JOIN contest_participants cp
           ON cp.contest_id = fa.contest_id AND cp.student_id = fa.student_id
)
SELECT
    st.student_id,
    CONCAT(st.last_name, ' ', st.first_name) AS student_name,
    COUNT(ps.problem_id) AS solved_count,
    COALESCE(SUM(ps.ac_minute + ps.wrong_before_ac * ps.penalty_minutes), 0) AS total_penalty_minutes,
    MAX(ps.first_ac_time) AS last_ac_time
FROM contest_participants part
JOIN students st ON st.student_id = part.student_id
LEFT JOIN problem_scores ps
       ON ps.contest_id = part.contest_id AND ps.student_id = part.student_id
WHERE part.contest_id = 1
GROUP BY st.student_id, st.last_name, st.first_name
ORDER BY solved_count DESC, total_penalty_minutes ASC, last_ac_time ASC, st.student_id ASC;

-- 2. Thống kê phân bố Verdict (AC, WA, TLE, MLE, RE, CE) theo Contest
SELECT
    verdict,
    COUNT(*) AS submission_count
FROM submissions
WHERE contest_id = 1
GROUP BY verdict
ORDER BY submission_count DESC;

-- 3. Thống kê tỷ lệ giải được từng bài (A, B, C, D...) trong Contest
SELECT
    cp.problem_label,
    p.problem_code,
    p.title,
    COUNT(s.submission_id) AS total_submissions,
    COUNT(DISTINCT CASE WHEN s.verdict = 'AC' THEN s.student_id END) AS accepted_students
FROM contest_problems cp
JOIN problems p ON p.problem_id = cp.problem_id
LEFT JOIN submissions s ON s.contest_id = cp.contest_id AND s.problem_id = cp.problem_id
WHERE cp.contest_id = 1
GROUP BY cp.problem_label, p.problem_code, p.title, cp.order_index
ORDER BY cp.order_index ASC;
