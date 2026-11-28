# Khởi Tạo Cơ Sở Dữ Liệu (`script-sql-thesis`)

Thư mục này chứa bộ script SQL chuẩn hóa (`utf8mb4_unicode_ci`) cho hệ thống **Luyện thi & Thi đấu Lập trình C/C++ theo chuẩn ICPC**:

1. `01_schema.sql`: Tạo database `icpc_oj_lms`, định nghĩa đầy đủ 12 bảng với khóa chính, khóa ngoại, `UNIQUE` và `CHECK` constraints.
2. `02_seed_data.sql`: Nạp dữ liệu mẫu cho 4 học phần (*Nhập Môn Lập Trình*, *Kỹ Thuật Lập Trình*, *Toán Rời Rạc*, *Cấu Trúc Dữ Liệu & Giải Thuật*), 8 bài tập C/C++ có Sample & Hidden Test Cases, kỳ thi mẫu và tài khoản BCrypt.
3. `03_icpc_queries.sql`: Các câu truy vấn chuẩn phục vụ Bảng xếp hạng ICPC (Solved Count + Penalty 20 phút) và thống kê kết quả chấm.

## Cách chạy với MariaDB / MySQL

```bash
mysql -u root -p < script-sql-thesis/01_schema.sql
mysql -u root -p < script-sql-thesis/02_seed_data.sql
```

> **Lưu ý**: Nếu chạy Backend ở chế độ phát triển nhanh (`--spring.profiles.active=dev`), hệ thống tự động sử dụng cơ sở dữ liệu H2 và `DataSeeder` nạp sẵn bộ dữ liệu mẫu mà không cần cài đặt MariaDB thủ công.
