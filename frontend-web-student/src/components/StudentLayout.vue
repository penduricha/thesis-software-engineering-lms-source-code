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
  <div>
    <header class="topbar">
      <div class="topbar-links">
        <strong style="font-size: 1.05rem; margin-right: 0.75rem;">ICPC C/C++ Arena</strong>
        <router-link to="/contests" class="topbar-link">Kỳ Thi & Luyện Tập</router-link>
        <router-link to="/submissions" class="topbar-link">Lịch Sử Nộp Bài</router-link>
      </div>

      <div style="display: flex; align-items: center; gap: 0.75rem; font-size: 0.85rem;">
        <span>
          <strong>{{ user?.fullName }}</strong>
          ({{ user?.userId }} — {{ user?.className }})
        </span>
        <button class="btn btn-secondary btn-sm" @click="showPwdModal = true">Đổi MK</button>
        <button class="btn btn-danger btn-sm" @click="logout">Đăng xuất</button>
      </div>
    </header>

    <main class="container">
      <slot />
    </main>

    <div v-if="showPwdModal" class="modal-backdrop" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 420px;">
        <h3 style="margin-top: 0;">Đổi mật khẩu sinh viên</h3>
        <div v-if="pwdError" class="alert-error">{{ pwdError }}</div>
        <div v-if="pwdSuccess" class="alert-success">{{ pwdSuccess }}</div>
        <form @submit.prevent="submitPasswordChange">
          <div style="margin-bottom: 0.85rem;">
            <label style="display: block; font-weight: 600; margin-bottom: 0.3rem;">Mật khẩu hiện tại</label>
            <input v-model="currentPassword" type="password" class="input" required />
          </div>
          <div style="margin-bottom: 1rem;">
            <label style="display: block; font-weight: 600; margin-bottom: 0.3rem;">Mật khẩu mới</label>
            <input v-model="newPassword" type="password" minlength="6" class="input" required />
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showPwdModal = false">Đóng</button>
            <button type="submit" class="btn btn-primary">Lưu mật khẩu</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
