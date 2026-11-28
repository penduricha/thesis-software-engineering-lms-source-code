<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { clearAuthSession, extractErrorMessage, getStoredUser } from '@/services/api';

const router = useRouter();
const user = ref(getStoredUser());
const showPwdModal = ref(false);
const currentPassword = ref('');
const newPassword = ref('');
const pwdError = ref('');
const pwdSuccess = ref('');

function logout() {
  clearAuthSession();
  router.push('/login');
}

async function submitPasswordChange() {
  pwdError.value = '';
  pwdSuccess.value = '';
  try {
    await api.post('/auth/change-password', {
      currentPassword: currentPassword.value,
      newPassword: newPassword.value
    });
    pwdSuccess.value = 'Đổi mật khẩu thành công.';
    currentPassword.value = '';
    newPassword.value = '';
  } catch (err) {
    pwdError.value = extractErrorMessage(err);
  }
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div>
        <div class="brand-title">ICPC C/C++ Judge</div>
        <div class="brand-sub">Cổng Quản Trị Giảng Viên</div>

        <nav>
          <router-link to="/courses" class="nav-link">Lớp Học Phần & Kỳ Thi</router-link>
          <router-link to="/problems" class="nav-link">Ngân Hàng Bài Tập C/C++</router-link>
        </nav>
      </div>

      <div>
        <div style="font-size: 0.85rem; margin-bottom: 0.75rem; color: #cbd5e1;">
          <strong>{{ user?.fullName || 'Giảng viên' }}</strong>
          <div style="font-size: 0.76rem; color: #94a3b8;">Mã GV: {{ user?.userId }}</div>
        </div>
        <button class="btn btn-secondary btn-sm" style="width: 100%; margin-bottom: 0.45rem;" @click="showPwdModal = true">
          Đổi mật khẩu
        </button>
        <button class="btn btn-danger btn-sm" style="width: 100%;" @click="logout">
          Đăng xuất
        </button>
      </div>
    </aside>

    <main class="main-area">
      <slot />
    </main>

    <div v-if="showPwdModal" class="modal-backdrop" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 440px;">
        <h3 style="margin-top: 0;">Đổi mật khẩu giảng viên</h3>
        <div v-if="pwdError" class="alert-error">{{ pwdError }}</div>
        <div v-if="pwdSuccess" class="alert-success">{{ pwdSuccess }}</div>
        <form @submit.prevent="submitPasswordChange">
          <div class="form-group">
            <label>Mật khẩu hiện tại</label>
            <input v-model="currentPassword" type="password" class="input" required />
          </div>
          <div class="form-group">
            <label>Mật khẩu mới (tối thiểu 6 ký tự)</label>
            <input v-model="newPassword" type="password" class="input" minlength="6" required />
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showPwdModal = false">Đóng</button>
            <button type="submit" class="btn btn-primary">Lưu thay đổi</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
