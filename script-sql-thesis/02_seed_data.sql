-- =============================================================================
-- HỆ THỐNG LUYỆN THI & THI ĐẤU LẬP TRÌNH C/C++ CHUẨN ICPC
-- File: 02_seed_data.sql (Dữ liệu mẫu 4 môn học: NMLT, KTLT, Toán Rời Rạc, Giải Thuật)
-- Tài khoản mẫu (Mật khẩu mặc định đã băm BCrypt của '123456'):
--   + Giảng viên: GV1120009 / 123456 | GV1120013 / 123456 | GV1120050 / 123456
--   + Sinh viên : 22662381 / 123456 | 21130831 / 123456 | 21094561 / 123456 | 22662361 / 123456
--   + Mật khẩu phòng thi có khóa (Contest 2): ICPC2026
-- =============================================================================

USE icpc_oj_lms;
SET NAMES utf8mb4;

-- 1. Giảng viên (Mật khẩu mặc định: 123456)
INSERT INTO lecturers (lecturer_id, full_name, email, phone_number, password_hash) VALUES
('GV1120009', 'Tôn Long Phước', 'tonlongphuoc@iuh.edu.vn', '0933227272', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2'),
('GV1120013', 'Nguyễn Thị Hoàng Khánh', 'hoangkhanh@iuh.edu.vn', '0903444795', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2'),
('GV1120050', 'Nguyễn Văn Thắng', 'vanthang@iuh.edu.vn', '0918153584', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2');

-- 2. Lớp học phần thuộc 4 môn mục tiêu
INSERT INTO courses (course_id, course_code, class_name, course_name, subject_area, semester, start_year, end_year) VALUES
(1, 'IT101-K20A', 'DHKTPM20A', 'Nhập Môn Lập Trình (C/C++)', 'INTRO_PROG', 1, 2026, 2027),
(2, 'IT102-K20B', 'DHKTPM20B', 'Kỹ Thuật Lập Trình C/C++', 'PROG_TECH', 1, 2026, 2027),
(3, 'IT201-K20A', 'DHHTTT20A', 'Toán Rời Rạc & Lý Thuyết Đồ Thị', 'DISCRETE_MATH', 1, 2026, 2027),
(4, 'IT202-K20A', 'DHKTPM20ATT', 'Cấu Trúc Dữ Liệu & Giải Thuật', 'DSA', 1, 2026, 2027);

-- 3. Phân công Giảng viên - Lớp học phần
INSERT INTO course_lecturers (course_id, lecturer_id) VALUES
(1, 'GV1120009'),
(4, 'GV1120009'),
(2, 'GV1120050'),
(3, 'GV1120013');

-- 4. Sinh viên (Mật khẩu mặc định: 123456)
INSERT INTO students (student_id, last_name, first_name, gender, date_of_birth, password_hash, course_id) VALUES
('22662381', 'Nguyễn Vũ Minh', 'Hoàng', 'MALE', '2004-12-17', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 1),
('23636361', 'Trần Lê Minh', 'Thiện', 'MALE', '2005-07-30', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 1),
('21130831', 'Lê Vũ', 'Hưng', 'MALE', '2003-11-25', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 2),
('22662361', 'Trần Thanh', 'Biên', 'MALE', '2004-06-23', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 2),
('21094561', 'Đặng Hồ Đức', 'Huy', 'MALE', '2003-02-19', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 3),
('23652091', 'Trần Long', 'Thuận', 'MALE', '2005-12-29', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 4),
('23634241', 'Phạm Hồ Thảo', 'Vi', 'FEMALE', '2005-07-26', '$2a$10$stDiUZ/8K383WwXtqt91Y.Z0FGBFVDv74vHU1DI3SY.x.W3lGbvQ2', 4);

-- 5. Ngân hàng 8 bài toán lập trình thi đấu C/C++ trải đều 4 môn học
INSERT INTO problems (
    problem_id, problem_code, title, subject_area, difficulty,
    description, input_format, output_format, constraints_info,
    time_limit_ms, memory_limit_mb, starter_code_c, starter_code_cpp, created_by
) VALUES
-- [1] Nhập Môn Lập Trình - Bài 1
(1, 'NMLT001', 'Số Nguyên Tố Có Tổng Chữ Số Nguyên Tố', 'INTRO_PROG', 'EASY',
'Cho hai số nguyên dương L và R. Một số nguyên dương X được gọi là "số song nguyên tố" nếu bản thân X là số nguyên tố và tổng các chữ số của X trong hệ thập phân cũng là một số nguyên tố.\n\nHãy đếm xem trong đoạn [L, R] có bao nhiêu số song nguyên tố.',
'Một dòng duy nhất chứa hai số nguyên dương L và R cách nhau bởi một khoảng trắng.',
'In ra một số nguyên duy nhất là số lượng số song nguyên tố trong đoạn [L, R].',
'1 <= L <= R <= 10^6',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int L, R;\n    if (scanf("%d %d", &L, &R) != 2) return 0;\n    // TODO: Đếm số song nguyên tố trong [L, R]\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int L, R;\n    if (!(cin >> L >> R)) return 0;\n    // TODO: Đếm số song nguyên tố trong [L, R]\n    return 0;\n}\n',
'GV1120009'),

-- [2] Nhập Môn Lập Trình - Bài 2
(2, 'NMLT002', 'Tổng Dãy Số Chẵn Lẻ Xen Kẽ', 'INTRO_PROG', 'EASY',
'Cho mảng A gồm N số nguyên. Hãy tính hiệu S = (Tổng các phần tử có giá trị chẵn) - (Tổng các phần tử có giá trị lẻ) trong mảng.',
'Dòng đầu tiên chứa số nguyên dương N.\nDòng thứ hai chứa N số nguyên A[1], A[2], ..., A[N].',
'In ra một số nguyên duy nhất là giá trị S.',
'1 <= N <= 2 * 10^5\n-10^9 <= A[i] <= 10^9 (Lưu ý dùng kiểu long long 64-bit)',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n;\n    if (scanf("%d", &n) != 1) return 0;\n    // TODO: Tính tổng chẵn trừ tổng lẻ\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    if (!(cin >> n)) return 0;\n    // TODO: Tính tổng chẵn trừ tổng lẻ\n    return 0;\n}\n',
'GV1120009'),

-- [3] Kỹ Thuật Lập Trình - Bài 1
(3, 'KTLT001', 'Xoay Ma Trận Vuông 90 Độ Thuận Chiều Kim Đồng Hồ', 'PROG_TECH', 'EASY',
'Cho ma trận vuông A kích thước N x N gồm các số nguyên. Hãy in ra ma trận sau khi xoay 90 độ theo chiều kim đồng hồ.',
'Dòng đầu tiên chứa số nguyên dương N.\nN dòng tiếp theo, mỗi dòng chứa N số nguyên biểu diễn ma trận A.',
'In ra N dòng, mỗi dòng gồm N số nguyên cách nhau bởi đúng một khoảng trắng là ma trận sau khi xoay.',
'1 <= N <= 500\n-10^6 <= A[i][j] <= 10^6',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n;\n    if (scanf("%d", &n) != 1) return 0;\n    // TODO: Đọc ma trận và in ma trận xoay 90 độ\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    if (!(cin >> n)) return 0;\n    // TODO: Đọc ma trận và in ma trận xoay 90 độ\n    return 0;\n}\n',
'GV1120050'),

-- [4] Kỹ Thuật Lập Trình - Bài 2
(4, 'KTLT002', 'Đệ Quy & Nhánh Cận: Đếm Tập Con Có Tổng Bằng S', 'PROG_TECH', 'MEDIUM',
'Cho mảng gồm N số nguyên dương và số nguyên dương S. Hãy đếm số cách chọn một tập con các chỉ số từ mảng sao cho tổng giá trị các phần tử được chọn đúng bằng S.',
'Dòng đầu chứa hai số nguyên dương N và S.\nDòng thứ hai chứa N số nguyên dương A[1..N].',
'In ra số lượng tập con có tổng đúng bằng S.',
'1 <= N <= 20\n1 <= S <= 10^7\n1 <= A[i] <= 10^6',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n;\n    long long S;\n    if (scanf("%d %lld", &n, &S) != 2) return 0;\n    // TODO: Đếm số tập con có tổng bằng S\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    long long S;\n    if (!(cin >> n >> S)) return 0;\n    // TODO: Đếm số tập con có tổng bằng S\n    return 0;\n}\n',
'GV1120050'),

-- [5] Toán Rời Rạc - Bài 1
(5, 'TRR001', 'Đếm Thành Phần Liên Thông Của Đồ Thị Vô Hướng', 'DISCRETE_MATH', 'MEDIUM',
'Cho đồ thị vô hướng gồm N đỉnh (đánh số từ 1 đến N) và M cạnh. Hãy đếm số thành phần liên thông của đồ thị.',
'Dòng đầu tiên chứa hai số nguyên N và M.\nM dòng tiếp theo, mỗi dòng chứa hai số nguyên u, v mô tả cạnh nối giữa đỉnh u và đỉnh v.',
'In ra một số nguyên duy nhất là số thành phần liên thông của đồ thị.',
'1 <= N <= 10^5\n0 <= M <= 2 * 10^5\n1 <= u, v <= N',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n, m;\n    if (scanf("%d %d", &n, &m) != 2) return 0;\n    // TODO: Đếm số thành phần liên thông (DFS/BFS/DSU)\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n, m;\n    if (!(cin >> n >> m)) return 0;\n    // TODO: Đếm số thành phần liên thông (DFS/BFS/DSU)\n    return 0;\n}\n',
'GV1120013'),

-- [6] Toán Rời Rạc - Bài 2
(6, 'TRR002', 'Tổ Hợp Chập K Của N Modulo 10^9 + 7', 'DISCRETE_MATH', 'MEDIUM',
'Cho Q truy vấn, mỗi truy vấn gồm hai số nguyên không âm N và K. Hãy tính giá trị tổ hợp C(N, K) chia lấy dư cho 1000000007 (10^9 + 7).',
'Dòng đầu tiên chứa số nguyên dương Q.\nQ dòng tiếp theo, mỗi dòng chứa hai số nguyên N và K.',
'Ứng với mỗi truy vấn, in ra kết quả C(N, K) mod (10^9 + 7) trên một dòng.',
'1 <= Q <= 10^5\n0 <= K <= N <= 10^6',
1500, 256,
'#include <stdio.h>\n\nint main(void) {\n    int q;\n    if (scanf("%d", &q) != 1) return 0;\n    // TODO: Tiền xử lý giai thừa & nghịch đảo modulo\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int q;\n    if (!(cin >> q)) return 0;\n    // TODO: Tiền xử lý giai thừa & nghịch đảo modulo\n    return 0;\n}\n',
'GV1120013'),

-- [7] Cấu Trúc Dữ Liệu & Giải Thuật - Bài 1
(7, 'DSA001', 'Đường Đi Ngắn Nhất Dijkstra', 'DSA', 'HARD',
'Cho đồ thị có hướng có trọng số không âm gồm N đỉnh (1..N) và M cung. Hãy tìm độ dài đường đi ngắn nhất từ đỉnh 1 đến đỉnh N. Nếu không tồn tại đường đi, in ra -1.',
'Dòng đầu tiên chứa hai số nguyên N và M.\nM dòng tiếp theo, mỗi dòng gồm ba số nguyên u, v, w mô tả cung có hướng từ u đến v với trọng số w.',
'In ra một số nguyên duy nhất là độ dài đường đi ngắn nhất từ 1 đến N (hoặc -1 nếu không thể đi tới).',
'2 <= N <= 10^5\n1 <= M <= 2 * 10^5\n0 <= w <= 10^9',
1500, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n, m;\n    if (scanf("%d %d", &n, &m) != 2) return 0;\n    // TODO: Thuật toán Dijkstra với Heap\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n, m;\n    if (!(cin >> n >> m)) return 0;\n    // TODO: Thuật toán Dijkstra với priority_queue\n    return 0;\n}\n',
'GV1120009'),

-- [8] Cấu Trúc Dữ Liệu & Giải Thuật - Bài 2
(8, 'DSA002', 'Dãy Con Tăng Dài Nhất (LIS O(N log N))', 'DSA', 'HARD',
'Cho dãy A gồm N số nguyên. Hãy tìm độ dài của dãy con tăng nghiêm ngặt dài nhất (không nhất thiết liên tiếp) của dãy A.',
'Dòng đầu tiên chứa số nguyên dương N.\nDòng thứ hai chứa N số nguyên A[1], A[2], ..., A[N].',
'In ra một số nguyên duy nhất là độ dài dãy con tăng nghiêm ngặt dài nhất.',
'1 <= N <= 2 * 10^5\n-10^9 <= A[i] <= 10^9',
1000, 256,
'#include <stdio.h>\n\nint main(void) {\n    int n;\n    if (scanf("%d", &n) != 1) return 0;\n    // TODO: Tìm kiếm nhị phân O(N log N)\n    return 0;\n}\n',
'#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    if (!(cin >> n)) return 0;\n    // TODO: lower_bound O(N log N)\n    return 0;\n}\n',
'GV1120009');

-- 6. Bộ kiểm thử (Sample & Hidden Test Cases) cho 8 bài toán
INSERT INTO test_cases (problem_id, order_index, stdin_data, expected_output, is_sample, explanation) VALUES
-- NMLT001: Số song nguyên tố trong [L, R]
(1, 1, '1 20\n', '5\n', TRUE, 'Trong [1, 20] có 5 số song nguyên tố: 2, 3, 5, 7, 11 (tổng chữ số = 2).'),
(1, 2, '10 30\n', '3\n', TRUE, 'Trong [10, 30] có 3 số song nguyên tố: 11 (tổng 2), 23 (tổng 5), 29 (tổng 11).'),
(1, 3, '1 100\n', '14\n', FALSE, 'Hidden test đoạn [1, 100]'),
(1, 4, '100 1000\n', '75\n', FALSE, 'Hidden test đoạn [100, 1000]'),
-- NMLT002: Tổng chẵn trừ tổng lẻ
(2, 1, '5\n2 5 8 3 4\n', '6\n', TRUE, 'Tổng chẵn = 2 + 8 + 4 = 14; Tổng lẻ = 5 + 3 = 8; Hiệu = 14 - 8 = 6.'),
(2, 2, '4\n1 3 5 7\n', '-16\n', TRUE, 'Không có số chẵn, tổng lẻ = 16 -> kết quả -16.'),
(2, 3, '6\n1000000000 1000000000 1000000000 1 1 1\n', '2999999997\n', FALSE, 'Kiểm tra tràn số 32-bit int'),

-- KTLT001: Xoay ma trận 90 độ
(3, 1, '3\n1 2 3\n4 5 6\n7 8 9\n', '7 4 1\n8 5 2\n9 6 3\n', TRUE, 'Ma trận 3x3 xoay 90 độ thuận chiều kim đồng hồ.'),
(3, 2, '2\n10 20\n30 40\n', '30 10\n40 20\n', FALSE, 'Ma trận 2x2'),
(3, 3, '1\n42\n', '42\n', FALSE, 'Ma trận biên 1x1'),

-- KTLT002: Đếm tập con có tổng S
(4, 1, '5 10\n2 3 5 7 8\n', '3\n', TRUE, 'Các tập con: {2, 3, 5}, {2, 8}, {3, 7}.'),
(4, 2, '4 5\n1 2 3 4\n', '2\n', TRUE, 'Các tập con: {1, 4}, {2, 3}.'),
(4, 3, '6 100\n1 2 3 4 5 6\n', '0\n', FALSE, 'Không có tập con thỏa mãn'),

-- TRR001: Đếm thành phần liên thông
(5, 1, '5 3\n1 2\n2 3\n4 5\n', '2\n', TRUE, 'Hai thành phần liên thông là {1, 2, 3} và {4, 5}.'),
(5, 2, '4 0\n', '4\n', TRUE, 'Đồ thị rỗng gồm 4 đỉnh cô lập.'),
(5, 3, '6 5\n1 2\n2 3\n3 4\n4 5\n5 6\n', '1\n', FALSE, 'Đồ thị liên thông hoàn toàn'),

-- TRR002: C(N, K) mod 10^9+7
(6, 1, '3\n5 2\n10 3\n6 0\n', '10\n120\n1\n', TRUE, 'C(5,2)=10, C(10,3)=120, C(6,0)=1.'),
(6, 2, '2\n100 50\n1000 500\n', '538992043\n159835829\n', FALSE, 'Số lớn kiểm tra nghịch đảo modulo Fermat'),

-- DSA001: Dijkstra
(7, 1, '4 5\n1 2 2\n1 3 5\n2 3 1\n2 4 7\n3 4 3\n', '6\n', TRUE, 'Đường đi ngắn nhất: 1 -> 2 -> 3 -> 4 có tổng trọng số 2 + 1 + 3 = 6.'),
(7, 2, '3 1\n1 2 10\n', '-1\n', TRUE, 'Không có đường đi tới đỉnh 3.'),
(7, 3, '5 6\n1 2 1000000000\n2 3 1000000000\n3 4 1000000000\n4 5 1000000000\n1 5 5000000000\n1 3 1500000000\n', '3500000000\n', FALSE, 'Kiểm tra tràn số long long trong khoảng cách Dijkstra'),

-- DSA002: LIS O(N log N)
(8, 1, '6\n10 9 2 5 3 7\n', '3\n', TRUE, 'Dãy con tăng dài nhất là [2, 5, 7] hoặc [2, 3, 7] độ dài 3.'),
(8, 2, '8\n10 22 9 33 21 50 41 60\n', '5\n', TRUE, 'LIS: [10, 22, 33, 50, 60] độ dài 5.'),
(8, 3, '5\n5 4 3 2 1\n', '1\n', FALSE, 'Dãy giảm nghiêm ngặt');

-- 7. Kỳ thi / Contest mẫu
INSERT INTO contests (
    contest_id, course_id, title, contest_type,
    start_time, end_time, duration_minutes,
    access_password_hash, penalty_minutes, allow_c, allow_cpp, created_by
) VALUES
(1, 1, 'Luyện Tập Tuần 1 - Nhập Môn Lập Trình C/C++ (ICPC Warmup)', 'PRACTICE',
 '2025-01-01 00:00:00', '2030-12-31 23:59:59', 120,
 NULL, 20, TRUE, TRUE, 'GV1120009'),

(2, 4, 'ICPC Contest Giữa Kỳ - Cấu Trúc Dữ Liệu & Giải Thuật', 'MIDTERM',
 '2025-01-01 00:00:00', '2030-12-31 23:59:59', 180,
 '$2a$10$31/65.1eg939BLzfziDDdessvkAzhXnOhiFXCj/tfyJ2cBEHHMvOe', 20, TRUE, TRUE, 'GV1120009'),

(3, 2, 'Thực Hành Kỹ Thuật Lập Trình - Mảng 2 Chiều & Quay Lui', 'CONTEST',
 '2025-01-01 00:00:00', '2030-12-31 23:59:59', 90,
 NULL, 20, TRUE, TRUE, 'GV1120050'),

(4, 3, 'Olympic Toán Rời Rạc & Lý Thuyết Đồ Thị', 'CONTEST',
 '2025-01-01 00:00:00', '2030-12-31 23:59:59', 120,
 NULL, 20, TRUE, TRUE, 'GV1120013');

-- 8. Gán bài toán A, B, C, D vào các Contest
INSERT INTO contest_problems (contest_id, problem_id, problem_label, order_index) VALUES
(1, 1, 'A', 1),
(1, 2, 'B', 2),
(2, 5, 'A', 1),
(2, 6, 'B', 2),
(2, 7, 'C', 3),
(2, 8, 'D', 4),
(3, 3, 'A', 1),
(3, 4, 'B', 2),
(4, 5, 'A', 1),
(4, 6, 'B', 2);

-- 9. Dữ liệu tham gia & bài nộp mẫu trên Contest 1 để minh họa Bảng xếp hạng ICPC
INSERT INTO contest_participants (contest_id, student_id, joined_at) VALUES
(1, '22662381', DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
(1, '23636361', DATE_SUB(NOW(), INTERVAL 30 MINUTE));

INSERT INTO submissions (
    submission_id, contest_id, problem_id, student_id, language, source_code,
    verdict, passed_test_count, total_test_count, execution_time_ms, memory_kb, compile_message, submitted_at
) VALUES
(1, 1, 1, '22662381', 'CPP',
 '#include <bits/stdc++.h>\nusing namespace std;\nbool isPrime(int n){ if(n<2) return false; for(int i=2;i*i<=n;i++) if(n%i==0) return false; return true; }\nint sumDig(int n){ int s=0; while(n){ s+=n%10; n/=10; } return s; }\nint main(){ int L,R,c=0; cin>>L>>R; for(int x=L;x<=R;x++) if(isPrime(x)&&isPrime(sumDig(x))) c++; cout<<c<<"\\n"; }',
 'AC', 4, 4, 18, 3420, NULL, DATE_SUB(NOW(), INTERVAL 18 MINUTE)),

(2, 1, 2, '22662381', 'CPP',
 '#include <bits/stdc++.h>\nusing namespace std;\nint main(){ int n; cin>>n; int s=0; for(int i=0;i<n;i++){ int x; cin>>x; s += (x%2==0 ? x : -x); } cout<<s<<"\\n"; }',
 'WA', 2, 3, 15, 3400, NULL, DATE_SUB(NOW(), INTERVAL 10 MINUTE)),

(3, 1, 2, '22662381', 'CPP',
 '#include <bits/stdc++.h>\nusing namespace std;\nint main(){ int n; cin>>n; long long s=0; for(int i=0;i<n;i++){ long long x; cin>>x; s += (x%2==0 ? x : -x); } cout<<s<<"\\n"; }',
 'AC', 3, 3, 22, 3450, NULL, DATE_SUB(NOW(), INTERVAL 5 MINUTE)),

(4, 1, 1, '23636361', 'C',
 '#include <stdio.h>\nint isPrime(int n){ if(n<2) return 0; for(int i=2;i*i<=n;i++) if(n%i==0) return 0; return 1; }\nint sumDig(int n){ int s=0; while(n){ s+=n%10; n/=10; } return s; }\nint main(void){ int L,R,c=0; scanf("%d %d",&L,&R); for(int x=L;x<=R;x++) if(isPrime(x)&&isPrime(sumDig(x))) c++; printf("%d\\n",c); return 0; }',
 'AC', 4, 4, 9, 1820, NULL, DATE_SUB(NOW(), INTERVAL 11 MINUTE));
