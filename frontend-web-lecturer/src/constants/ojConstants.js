export const SUBJECT_AREAS = [
  { value: 'INTRO_PROG', label: 'Nhập Môn Lập Trình' },
  { value: 'PROG_TECH', label: 'Kỹ Thuật Lập Trình' },
  { value: 'DISCRETE_MATH', label: 'Toán Rời Rạc' },
  { value: 'DSA', label: 'Cấu Trúc Dữ Liệu & Giải Thuật' }
];

export const DIFFICULTIES = [
  { value: 'EASY', label: 'Cơ bản (Easy)' },
  { value: 'MEDIUM', label: 'Trung bình (Medium)' },
  { value: 'HARD', label: 'Nâng cao (Hard)' }
];

export const CONTEST_TYPES = [
  { value: 'PRACTICE', label: 'Luyện tập thường xuyên' },
  { value: 'CONTEST', label: 'Thi đấu ICPC trên lớp' },
  { value: 'MIDTERM', label: 'Kiểm tra Giữa kỳ' },
  { value: 'FINAL', label: 'Thi Cuối kỳ' }
];

export const DEFAULT_STARTER_C = `#include <stdio.h>

int main(void) {
    // Đọc dữ liệu từ stdin và in kết quả ra stdout
    return 0;
}
`;

export const DEFAULT_STARTER_CPP = `#include <bits/stdc++.h>
using namespace std;

int main() {
    ios::sync_with_stdio(false);
    cin.tie(nullptr);
    // Đọc dữ liệu từ cin và in kết quả ra cout
    return 0;
}
`;
