<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { extractErrorMessage, saveAuthSession } from '@/services/api';

const router = useRouter();
const username = ref('GV1120009');
const password = ref('123456');
const showPassword = ref(false);
const loading = ref(false);
const errorMsg = ref('');

const demoAccounts = [
  { id: 'GV1120009', name: 'ThS. Tôn Long Phước', desc: 'Nhập Môn Lập Trình & CTDL-GT' },
  { id: 'GV1120050', name: 'ThS. Nguyễn Văn Thắng', desc: 'Kỹ Thuật Lập Trình C/C++' },
  { id: 'GV1120013', name: 'ThS. Nguyễn Thị Hoàng Khánh', desc: 'Toán Rời Rạc & Lý Thuyết Đồ Thị' }
];

function selectDemo(acc) {
  username.value = acc.id;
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
      role: 'LECTURER'
    });
    saveAuthSession(data.accessToken, data.user);
    router.push('/courses');
  } catch (err) {
    errorMsg.value = extractErrorMessage(err, 'Thông tin đăng nhập không chính xác.');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="min-height: 100dvh; display: flex; flex-direction: column; background: var(--bg);">
    <!-- Topbar thương hiệu chuẩn UI_Accept_v11 (#004b87) -->
    <header class="topbar" style="padding-left: var(--page-padding-x);">
      <div class="logo-link">
        <span class="logo-badge">OJ</span>
        <span class="logo-text">
          <strong>ICPC Judge Studio</strong>
          <span>Cổng Quản Trị Kỳ Thi &amp; Ngân Hàng Đề C/C++</span>
        </span>
      </div>
      <span class="badge" style="margin-left: auto; background: rgba(255,255,255,0.16); color: #fff; border-color: rgba(255,255,255,0.28);">
        Giảng Viên Khoa CNTT
      </span>
    </header>

    <div class="container py-4 py-lg-5 my-auto">
      <div class="row g-4 align-items-center justify-content-center">
        <!-- Giới thiệu bên trái -->
        <div class="col-12 col-lg-6">
          <div class="icard" style="background: linear-gradient(145deg, var(--primary-soft) 0%, #ffffff 72%);">
            <div class="d-inline-flex align-items-center gap-2 mb-3">
              <span class="badge badge-RUNNING">● Trình chấm gcc / g++ tự động</span>
              <span class="badge subj-INTRO_PROG">100% Pure ICPC</span>
            </div>

            <h1 style="font-size: 1.82rem; font-weight: 800; line-height: 1.26; color: var(--text); margin-bottom: 0.75rem;">
              Hệ Thống Quản Trị Thi &amp; Chấm Bài Lập Trình C/C++
            </h1>
            <p style="color: var(--text-muted); font-size: 0.94rem; margin-bottom: 1.25rem;">
              Thiết kế chuyên sâu cho 4 nhóm học phần nền tảng: biên soạn đề bài chuẩn vào/ra (<code>stdin</code> / <code>stdout</code>), chạy kiểm chứng bộ test mẫu &amp; ẩn trực tiếp với <code>g++ -O2</code> và theo dõi Bảng Xếp Hạng ICPC trực tuyến.
            </p>

            <div class="row g-2" style="font-size: 0.83rem;">
              <div class="col-12 col-sm-6">
                <div class="p-2" style="border-radius: 8px; background: var(--surface); border: 1px solid var(--border);">
                  <strong style="color: var(--primary);">Nhập Môn &amp; Kỹ Thuật LT</strong>
                  <div style="color: var(--text-muted);">Cấu trúc rẽ nhánh, vòng lặp, mảng, con trỏ &amp; đệ quy</div>
                </div>
              </div>
              <div class="col-12 col-sm-6">
                <div class="p-2" style="border-radius: 8px; background: var(--surface); border: 1px solid var(--border);">
                  <strong style="color: var(--success-strong);">Toán Rời Rạc &amp; CTDL-GT</strong>
                  <div style="color: var(--text-muted);">Tổ hợp, đồ thị, quy hoạch động &amp; cấu trúc dữ liệu</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Form Đăng nhập Giảng Viên -->
        <div class="col-12 col-lg-5">
          <div class="icard">
            <h2 style="margin: 0 0 0.25rem; font-size: 1.38rem; font-weight: 800;">
              Đăng nhập Cổng Giảng Viên
            </h2>
            <p style="margin: 0 0 1.2rem; font-size: 0.875rem; color: var(--text-muted);">
              Nhập mã giảng viên để quản lý lớp học phần, kỳ thi và ngân hàng đề.
            </p>

            <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

            <form @submit.prevent="handleLogin">
              <div class="form-group">
                <label for="lec-id">Mã giảng viên</label>
                <input
                  id="lec-id"
                  v-model="username"
                  class="input mono"
                  placeholder="Ví dụ: GV1120009"
                  autocomplete="username"
                  required
                />
              </div>

              <div class="form-group">
                <label for="lec-pwd">Mật khẩu</label>
                <div class="d-flex gap-2">
                  <input
                    id="lec-pwd"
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

              <button type="submit" class="btn btn-primary w-100 mt-1" style="min-height: 2.7rem;" :disabled="loading">
                {{ loading ? 'Đang xác thực...' : 'Đăng nhập Quản trị →' }}
              </button>
            </form>

            <div class="mt-4 pt-3" style="border-top: 1px solid var(--border);">
              <div style="font-size: 0.77rem; font-weight: 700; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.04em; margin-bottom: 0.55rem;">
                Tài khoản Giảng viên mẫu (Mật khẩu: <code>123456</code>)
              </div>
              <div class="d-flex flex-column gap-2">
                <button
                  v-for="acc in demoAccounts"
                  :key="acc.id"
                  type="button"
                  class="d-flex justify-content-between align-items-center text-start p-2"
                  style="border-radius: 8px; border: 1px solid var(--border); background: var(--tile); cursor: pointer;"
                  :style="username === acc.id ? 'border-color: var(--primary); background: var(--primary-soft);' : ''"
                  @click="selectDemo(acc)"
                >
                  <div>
                    <div style="font-size: 0.84rem; font-weight: 700; color: var(--text);">{{ acc.name }}</div>
                    <div style="font-size: 0.74rem; color: var(--text-muted);">{{ acc.desc }}</div>
                  </div>
                  <span class="badge subj-INTRO_PROG mono">{{ acc.id }}</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
