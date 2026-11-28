<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { extractErrorMessage, saveAuthSession } from '@/services/api';

const router = useRouter();
const username = ref('22662381');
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
      role: 'STUDENT'
    });
    saveAuthSession(data.accessToken, data.user);
    router.push('/contests');
  } catch (err) {
    errorMsg.value = extractErrorMessage(err, 'Đăng nhập không thành công.');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 1.5rem; background: linear-gradient(135deg, #0f172a 0%, #1d4ed8 100%);">
    <div class="card" style="max-width: 420px; width: 100%; padding: 2rem;">
      <h2 style="margin-top: 0; margin-bottom: 0.3rem;">ICPC C/C++ Arena</h2>
      <p style="color: var(--text-muted); font-size: 0.9rem; margin-top: 0; margin-bottom: 1.4rem;">
        Cổng Luyện Thi & Thi Đấu Lập Trình Cho Sinh Viên
      </p>

      <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

      <form @submit.prevent="handleLogin">
        <div style="margin-bottom: 0.9rem;">
          <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.3rem;">Mã số sinh viên (MSSV)</label>
          <input v-model="username" class="input" placeholder="VD: 22662381" required />
        </div>
        <div style="margin-bottom: 1.1rem;">
          <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.3rem;">Mật khẩu</label>
          <input v-model="password" type="password" class="input" required />
        </div>
        <button type="submit" class="btn btn-primary" style="width: 100%;" :disabled="loading">
          {{ loading ? 'Đang đăng nhập...' : 'Vào Hệ Thống Luyện Thi' }}
        </button>
      </form>

      <div style="margin-top: 1.25rem; font-size: 0.8rem; color: var(--text-muted); background: #f8fafc; padding: 0.7rem; border-radius: 8px;">
        <strong>MSSV mẫu:</strong> <code>22662381</code> (NMLT) hoặc <code>23652091</code> (DSA) — MK: <code>123456</code>
      </div>
    </div>
  </div>
</template>
