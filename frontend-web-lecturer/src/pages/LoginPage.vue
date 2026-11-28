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
  { id: 'GV1120009', name: 'Tôn Long Phước', desc: 'Nhập Môn LT & CTDL-GT' },
  { id: 'GV1120050', name: 'Nguyễn Văn Thắng', desc: 'Kỹ Thuật Lập Trình' },
  { id: 'GV1120013', name: 'Nguyễn Thị Hoàng Khánh', desc: 'Toán Rời Rạc' }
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
  <div style="min-height: 100vh; display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); background: #0b1120;">
    <!-- Panel giới thiệu bên trái -->
    <div style="padding: 3.5rem; display: flex; flex-direction: column; justify-content: space-between; color: #f8fafc; background: radial-gradient(circle at 20% 20%, rgba(37, 99, 235, 0.32), transparent 55%), linear-gradient(160deg, #0b1120 0%, #0f172a 100%);">
      <div>
        <div style="display: inline-flex; align-items: center; gap: 0.65rem; background: rgba(59, 130, 246, 0.15); border: 1px solid rgba(96, 165, 250, 0.3); padding: 0.4rem 0.85rem; border-radius: 999px; font-size: 0.8rem; color: #93c5fd; font-weight: 600; margin-bottom: 1.8rem;">
          <span>C11 & C++17 Online Judge</span>
          <span>•</span>
          <span>Chuẩn 100% Pure ICPC</span>
        </div>

        <h1 style="font-size: 2.25rem; line-height: 1.2; margin: 0 0 1rem; letter-spacing: -0.025em;">
          Không Gian Quản Trị Kỳ Thi & Ngân Hàng Đề C/C++
        </h1>
        <p style="color: #94a3b8; font-size: 1rem; max-width: 520px; margin: 0 0 2rem;">
          Biên soạn đề bài chuẩn vào/ra chuẩn (<code>stdin</code> / <code>stdout</code>), kiểm chứng bộ kiểm thử trực tiếp với trình biên dịch <code>gcc</code> / <code>g++</code> và giám sát Bảng xếp hạng ICPC theo thời gian thực.
        </p>

        <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0.85rem; max-width: 540px;">
          <div style="background: rgba(255,255,255,0.04); border: 1px solid rgba(148,163,184,0.14); padding: 0.9rem 1rem; border-radius: 12px;">
            <div style="font-weight: 700; font-size: 0.9rem; margin-bottom: 0.2rem;">Nhập Môn & Kỹ Thuật LT</div>
            <div style="font-size: 0.78rem; color: #94a3b8;">Cấu trúc điều khiển, mảng 2 chiều, đệ quy & quay lui</div>
          </div>
          <div style="background: rgba(255,255,255,0.04); border: 1px solid rgba(148,163,184,0.14); padding: 0.9rem 1rem; border-radius: 12px;">
            <div style="font-weight: 700; font-size: 0.9rem; margin-bottom: 0.2rem;">Toán Rời Rạc & CTDL-GT</div>
            <div style="font-size: 0.78rem; color: #94a3b8;">Tổ hợp, lý thuyết đồ thị, quy hoạch động & cấu trúc dữ liệu</div>
          </div>
        </div>
      </div>

      <div style="font-size: 0.8rem; color: #64748b; margin-top: 2rem;">
        Khoa Công Nghệ Thông Tin • Hệ thống Chấm bài Tự động C/C++
      </div>
    </div>

    <!-- Panel đăng nhập bên phải -->
    <div style="background: #f8fafc; display: flex; align-items: center; justify-content: center; padding: 2rem;">
      <div class="card" style="max-width: 440px; width: 100%; padding: 2.2rem; box-shadow: var(--shadow-md); margin-bottom: 0;">
        <h2 style="margin: 0 0 0.3rem; font-size: 1.45rem; letter-spacing: -0.02em;">Đăng nhập Cổng Giảng Viên</h2>
        <p style="color: var(--text-muted); font-size: 0.88rem; margin: 0 0 1.4rem;">
          Sử dụng mã giảng viên để truy cập lớp học phần và ngân hàng đề.
        </p>

        <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

        <form @submit.prevent="handleLogin">
          <div class="form-group">
            <label for="lec-id">Mã giảng viên</label>
            <input
              id="lec-id"
              v-model="username"
              class="input"
              placeholder="Ví dụ: GV1120009"
              autocomplete="username"
              required
            />
          </div>

          <div class="form-group">
            <label for="lec-pwd">Mật khẩu</label>
            <div style="position: relative;">
              <input
                id="lec-pwd"
                v-model="password"
                :type="showPassword ? 'text' : 'password'"
                class="input"
                style="padding-right: 4.5rem;"
                autocomplete="current-password"
                required
              />
              <button
                type="button"
                style="position: absolute; right: 0.55rem; top: 50%; transform: translateY(-50%); background: transparent; border: none; color: var(--primary); font-size: 0.78rem; font-weight: 600; cursor: pointer;"
                @click="showPassword = !showPassword"
              >
                {{ showPassword ? 'Ẩn' : 'Hiện' }}
              </button>
            </div>
          </div>

          <button type="submit" class="btn btn-primary" style="width: 100%; padding: 0.7rem; margin-top: 0.35rem;" :disabled="loading">
            {{ loading ? 'Đang xác thực tài khoản...' : 'Đăng nhập vào Studio →' }}
          </button>
        </form>

        <div style="margin-top: 1.5rem; padding-top: 1.15rem; border-top: 1px solid var(--border);">
          <div style="font-size: 0.78rem; font-weight: 700; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.04em; margin-bottom: 0.55rem;">
            Chọn nhanh tài khoản mẫu (MK: 123456)
          </div>
          <div style="display: flex; flex-direction: column; gap: 0.45rem;">
            <button
              v-for="acc in demoAccounts"
              :key="acc.id"
              type="button"
              style="display: flex; justify-content: space-between; align-items: center; padding: 0.5rem 0.75rem; border-radius: 8px; border: 1px solid var(--border); background: #fff; cursor: pointer; text-align: left; font-family: inherit; transition: border-color 0.15s;"
              :style="username === acc.id ? 'border-color: var(--primary); background: var(--primary-soft);' : ''"
              @click="selectDemo(acc)"
            >
              <div>
                <div style="font-size: 0.83rem; font-weight: 600; color: var(--text-main);">{{ acc.name }}</div>
                <div style="font-size: 0.74rem; color: var(--text-muted);">{{ acc.desc }}</div>
              </div>
              <code style="font-size: 0.78rem; font-weight: 700; color: var(--primary);">{{ acc.id }}</code>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
