<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { extractErrorMessage, saveAuthSession } from '@/services/api';

const router = useRouter();
const username = ref('GV1120009');
const password = ref('123456');
const loading = ref(false);
const errorMsg = ref('');

async function handleLogin() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const { data } = await api.post('/auth/login', {
      username: username.value,
      password: password.value,
      role: 'LECTURER'
    });
    saveAuthSession(data.accessToken, data.user);
    router.push('/courses');
  } catch (err) {
    errorMsg.value = extractErrorMessage(err, 'Đăng nhập thất bại.');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 1.5rem; background: linear-gradient(135deg, #0f172a 0%, #1e3a8a 100%);">
    <div class="card" style="max-width: 420px; width: 100%; padding: 2rem;">
      <h2 style="margin-top: 0; margin-bottom: 0.3rem;">Cổng Giảng Viên</h2>
      <p style="color: var(--text-muted); font-size: 0.9rem; margin-top: 0; margin-bottom: 1.4rem;">
        Hệ thống Luyện thi & Thi đấu Lập trình C/C++ chuẩn ICPC
      </p>

      <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label>Mã giảng viên</label>
          <input v-model="username" class="input" placeholder="Ví dụ: GV1120009" required />
        </div>
        <div class="form-group">
          <label>Mật khẩu</label>
          <input v-model="password" type="password" class="input" required />
        </div>
        <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.4rem;" :disabled="loading">
          {{ loading ? 'Đang xác thực...' : 'Đăng nhập hệ thống' }}
        </button>
      </form>

      <div style="margin-top: 1.25rem; font-size: 0.8rem; color: var(--text-muted); background: #f8fafc; padding: 0.7rem; border-radius: 8px;">
        <strong>Tài khoản mẫu:</strong> <code>GV1120009</code> / <code>123456</code>
      </div>
    </div>
  </div>
</template>
