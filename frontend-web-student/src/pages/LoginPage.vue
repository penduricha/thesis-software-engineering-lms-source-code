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
  <div style="min-height: 100vh; display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); background: #0b1120;">
    <!-- Hero giới thiệu bên trái -->
    <div style="padding: 3.5rem; display: flex; flex-direction: column; justify-content: space-between; color: #f8fafc; background: radial-gradient(circle at 80% 20%, rgba(37, 99, 235, 0.35), transparent 55%), linear-gradient(155deg, #0b1120 0%, #0f172a 100%);">
      <div>
        <div style="display: inline-flex; align-items: center; gap: 0.55rem; background: rgba(34, 197, 94, 0.14); border: 1px solid rgba(74, 222, 128, 0.3); padding: 0.38rem 0.85rem; border-radius: 999px; font-size: 0.78rem; color: #86efac; font-weight: 600; margin-bottom: 1.75rem;">
          <span>● Trình chấm tự động C11 & C++17</span>
          <span>•</span>
          <span>Chuẩn ICPC</span>
        </div>

        <h1 style="font-size: 2.3rem; line-height: 1.18; margin: 0 0 1rem; letter-spacing: -0.025em;">
          Đấu Trường Luyện Tập & Thi Lập Trình C/C++
        </h1>
        <p style="color: #94a3b8; font-size: 1rem; max-width: 520px; margin: 0 0 2rem;">
          Môi trường soạn thảo code tốc độ cao, chạy thử <code>Custom Input</code> không giới hạn và nhận phản hồi kết quả chấm <code>AC / WA / TLE / MLE / RE / CE</code> tức thì.
        </p>

        <div style="display: flex; flex-direction: column; gap: 0.7rem; max-width: 500px;">
          <div style="display: flex; align-items: center; gap: 0.75rem; background: rgba(255,255,255,0.04); border: 1px solid rgba(148,163,184,0.14); padding: 0.75rem 1rem; border-radius: 10px;">
            <span style="font-family: var(--font-mono); font-weight: 800; color: #60a5fa;">01</span>
            <span style="font-size: 0.87rem; color: #e2e8f0;">Tự động lưu nháp mã nguồn liên tục trong suốt thời gian làm bài</span>
          </div>
          <div style="display: flex; align-items: center; gap: 0.75rem; background: rgba(255,255,255,0.04); border: 1px solid rgba(148,163,184,0.14); padding: 0.75rem 1rem; border-radius: 10px;">
            <span style="font-family: var(--font-mono); font-weight: 800; color: #4ade80;">02</span>
            <span style="font-size: 0.87rem; color: #e2e8f0;">Chạy thử Sample & Custom stdin miễn phạt trước khi nộp chính thức</span>
          </div>
          <div style="display: flex; align-items: center; gap: 0.75rem; background: rgba(255,255,255,0.04); border: 1px solid rgba(148,163,184,0.14); padding: 0.75rem 1rem; border-radius: 10px;">
            <span style="font-family: var(--font-mono); font-weight: 800; color: #fbbf24;">03</span>
            <span style="font-size: 0.87rem; color: #e2e8f0;">Bảng xếp hạng ICPC trực tuyến vinh danh First-to-Solve từng bài</span>
          </div>
        </div>
      </div>

      <div style="font-size: 0.8rem; color: #64748b; margin-top: 2rem;">
        Nhập Môn Lập Trình • Kỹ Thuật Lập Trình • Toán Rời Rạc • CTDL & Giải Thuật
      </div>
    </div>

    <!-- Form đăng nhập bên phải -->
    <div style="background: #f8fafc; display: flex; align-items: center; justify-content: center; padding: 2rem;">
      <div class="card" style="max-width: 450px; width: 100%; padding: 2.15rem; box-shadow: var(--shadow-md); margin-bottom: 0;">
        <h2 style="margin: 0 0 0.25rem; font-size: 1.45rem; letter-spacing: -0.02em;">Đăng nhập Sinh Viên</h2>
        <p style="color: var(--text-muted); font-size: 0.88rem; margin: 0 0 1.35rem;">
          Nhập Mã số sinh viên (MSSV) để vào phòng luyện tập và thi đấu của lớp bạn.
        </p>

        <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

        <form @submit.prevent="handleLogin">
          <div style="margin-bottom: 0.9rem;">
            <label for="stu-id" style="display: block; font-weight: 600; font-size: 0.84rem; margin-bottom: 0.35rem;">Mã số sinh viên (MSSV)</label>
            <input
              id="stu-id"
              v-model="username"
              class="input"
              placeholder="Ví dụ: 22662381"
              autocomplete="username"
              required
            />
          </div>

          <div style="margin-bottom: 1.1rem;">
            <label for="stu-pwd" style="display: block; font-weight: 600; font-size: 0.84rem; margin-bottom: 0.35rem;">Mật khẩu</label>
            <div style="position: relative;">
              <input
                id="stu-pwd"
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

          <button type="submit" class="btn btn-primary" style="width: 100%; padding: 0.68rem;" :disabled="loading">
            {{ loading ? 'Đang đăng nhập...' : 'Vào Đấu Trường C/C++ →' }}
          </button>
        </form>

        <div style="margin-top: 1.4rem; padding-top: 1.1rem; border-top: 1px solid var(--border);">
          <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.04em; margin-bottom: 0.5rem;">
            Chuyển nhanh tài khoản mẫu 4 môn (MK: 123456)
          </div>
          <div style="display: flex; flex-direction: column; gap: 0.4rem;">
            <button
              v-for="stu in demoStudents"
              :key="stu.id"
              type="button"
              style="display: flex; justify-content: space-between; align-items: center; padding: 0.48rem 0.72rem; border-radius: 8px; border: 1px solid var(--border); background: #fff; cursor: pointer; text-align: left; font-family: inherit;"
              :style="username === stu.id ? 'border-color: var(--primary); background: var(--primary-soft);' : ''"
              @click="selectDemo(stu)"
            >
              <div>
                <div style="font-size: 0.82rem; font-weight: 600; color: var(--text-main);">{{ stu.name }}</div>
                <div style="font-size: 0.73rem; color: var(--text-muted);">{{ stu.course }}</div>
              </div>
              <code style="font-size: 0.78rem; font-weight: 700; color: var(--primary);">{{ stu.id }}</code>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
