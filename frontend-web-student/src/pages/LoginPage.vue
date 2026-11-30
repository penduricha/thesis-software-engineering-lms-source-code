<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { extractErrorMessage, saveAuthSession } from '@/services/api';

const router = useRouter();
const username = ref('22662381');
const password = ref('123456');
const showPassword = ref(false);
const loading = ref(false);
const errorMsg = ref('');

const demoStudents = [
  { id: '22662381', name: 'Nguyễn Vũ Minh Hoàng', course: 'Nhập Môn Lập Trình (DHKTPM20A)' },
  { id: '21130831', name: 'Lê Vũ Hưng', course: 'Kỹ Thuật Lập Trình (DHKTPM20B)' },
  { id: '21094561', name: 'Đặng Hồ Đức Huy', course: 'Toán Rời Rạc (DHHTTT20A)' },
  { id: '23652091', name: 'Trần Long Thuận', course: 'CTDL & Giải Thuật (DHKTPM20ATT)' }
];

function selectDemo(stu) {
  username.value = stu.id;
  password.value = '123456';
  errorMsg.value = '';
}

async function handleLogin() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const { data } = await api.post('/auth/login', {
      username: username.value.trim(),
      password: password.value,
      role: 'STUDENT'
    });
    saveAuthSession(data.accessToken, data.user);
    router.push('/contests');
  } catch (err) {
    errorMsg.value = extractErrorMessage(err, 'MSSV hoặc mật khẩu không chính xác.');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="min-height: 100dvh; display: flex; flex-direction: column; background: var(--bg);">
    <!-- Topbar thương hiệu chuẩn UI_Accept_v11 (#004b87) -->
    <header class="oj-topbar">
      <div class="logo-link">
        <span class="logo-badge">C++</span>
        <span class="logo-text">
          <strong>ICPC C/C++ Arena</strong>
          <span>Hệ Thống Thi &amp; Luyện Tập Lập Trình Thi Đấu</span>
        </span>
      </div>
      <span class="badge" style="background: rgba(255,255,255,0.16); color: #fff; border-color: rgba(255,255,255,0.28);">
        Pure ICPC Judge • C11 &amp; C++17
      </span>
    </header>

    <div class="container py-4 py-lg-5 my-auto">
      <div class="row g-4 align-items-center justify-content-center">
        <!-- Cột giới thiệu trực quan phong cách LeetCode + Học thuật -->
        <div class="col-12 col-lg-6">
          <div class="icard" style="background: linear-gradient(145deg, var(--primary-soft) 0%, #ffffff 70%);">
            <div class="d-inline-flex align-items-center gap-2 mb-3">
              <span class="badge verdict-AC">● Máy chấm C11 / C++17 sẵn sàng</span>
              <span class="b b-code">AC 100% Test Case</span>
            </div>

            <h1 style="font-size: 1.85rem; font-weight: 800; line-height: 1.25; color: var(--text); margin-bottom: 0.75rem;">
              Không Gian Luyện Tập &amp; Thi Đấu Thuật Toán C/C++
            </h1>
            <p style="color: var(--text-muted); font-size: 0.94rem; margin-bottom: 1.25rem;">
              Giao diện phòng thi chia đôi trực quan chuẩn LeetCode IDE: đọc đề, chạy thử từng Ví dụ mẫu miễn phạt, đối chiếu <code>stdout</code> tức thì và theo dõi Bảng Xếp Hạng ICPC theo thời gian thực.
            </p>

            <!-- Khung minh họa code nhỏ kiểu LeetCode -->
            <div style="border-radius: 10px; overflow: hidden; border: 1px solid var(--border); background: #0f172a; color: #e2e8f0; padding: 0.9rem 1.05rem; font-family: var(--font-mono); font-size: 0.8rem; line-height: 1.55; margin-bottom: 1.15rem;">
              <div style="color: #93c5fd; margin-bottom: 0.25rem;">// Chuẩn biên dịch: g++ -std=c++17 -O2 -pipe</div>
              <div><span style="color: #c084fc;">long long</span> <span style="color: #38bdf8;">solve</span>(<span style="color: #c084fc;">const</span> vector&lt;<span style="color: #c084fc;">long long</span>&gt;&amp; a) {</div>
              <div>&nbsp;&nbsp;&nbsp;&nbsp;<span style="color: #c084fc;">return</span> accumulate(a.begin(), a.end(), 0LL);</div>
              <div>} <span style="color: #4ade80;">// Verdict: AC (1 ms • 3/3 Test Cases)</span></div>
            </div>

            <div class="row g-2" style="font-size: 0.82rem;">
              <div class="col-6">
                <div class="p-2" style="border-radius: 8px; background: var(--surface); border: 1px solid var(--border);">
                  <strong style="color: var(--primary);">✓ Chạy thử miễn phạt</strong>
                  <div style="color: var(--text-muted);">So khớp ngay với Sample Output</div>
                </div>
              </div>
              <div class="col-6">
                <div class="p-2" style="border-radius: 8px; background: var(--surface); border: 1px solid var(--border);">
                  <strong style="color: var(--success-strong);">✓ Bảng điểm ICPC Live</strong>
                  <div style="color: var(--text-muted);">Vinh danh First-to-Solve từng bài</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Cột Form Đăng nhập + Chọn nhanh tài khoản mẫu -->
        <div class="col-12 col-lg-5">
          <div class="icard">
            <h2 style="margin: 0 0 0.25rem; font-size: 1.38rem; font-weight: 800;">
              Đăng nhập Cổng Sinh Viên
            </h2>
            <p style="margin: 0 0 1.2rem; font-size: 0.875rem; color: var(--text-muted);">
              Sử dụng Mã số sinh viên (MSSV) để truy cập kỳ thi của lớp học phần.
            </p>

            <div
              v-if="errorMsg"
              class="p-2 mb-3"
              style="border-radius: 8px; background: var(--danger-soft); border: 1px solid var(--danger-border); color: var(--danger-strong); font-size: 0.85rem; font-weight: 600;"
            >
              {{ errorMsg }}
            </div>

            <form @submit.prevent="handleLogin">
              <div class="mb-3">
                <label for="stu-id" style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.32rem;">
                  Mã số sinh viên (MSSV)
                </label>
                <input
                  id="stu-id"
                  v-model="username"
                  class="input mono"
                  placeholder="Ví dụ: 22662381"
                  autocomplete="username"
                  required
                />
              </div>

              <div class="mb-3">
                <label for="stu-pwd" style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.32rem;">
                  Mật khẩu
                </label>
                <div class="d-flex gap-2">
                  <input
                    id="stu-pwd"
                    v-model="password"
                    :type="showPassword ? 'text' : 'password'"
                    class="input"
                    autocomplete="current-password"
                    required
                  />
                  <button type="button" class="btn btn-secondary" @click="showPassword = !showPassword">
                    {{ showPassword ? 'Ẩn' : 'Hiện' }}
                  </button>
                </div>
              </div>

              <button type="submit" class="btn btn-primary w-100" style="min-height: 2.7rem;" :disabled="loading">
                {{ loading ? 'Đang đăng nhập...' : 'Vào Đấu Trường Lập Trình →' }}
              </button>
            </form>

            <!-- Danh sách chọn nhanh sinh viên mẫu từng học phần -->
            <div class="mt-4 pt-3" style="border-top: 1px solid var(--border);">
              <div style="font-size: 0.77rem; font-weight: 700; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.04em; margin-bottom: 0.55rem;">
                Chọn nhanh tài khoản mẫu (Mật khẩu: <code>123456</code>)
              </div>
              <div class="d-flex flex-column gap-2">
                <button
                  v-for="stu in demoStudents"
                  :key="stu.id"
                  type="button"
                  class="d-flex justify-content-between align-items-center text-start p-2"
                  style="border-radius: 8px; border: 1px solid var(--border); background: var(--tile); cursor: pointer;"
                  :style="username === stu.id ? 'border-color: var(--primary); background: var(--primary-soft);' : ''"
                  @click="selectDemo(stu)"
                >
                  <div>
                    <div style="font-size: 0.84rem; font-weight: 700; color: var(--text);">{{ stu.name }}</div>
                    <div style="font-size: 0.74rem; color: var(--text-muted);">{{ stu.course }}</div>
                  </div>
                  <span class="b b-code">{{ stu.id }}</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
