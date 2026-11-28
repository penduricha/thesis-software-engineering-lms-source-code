<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { clearAuthSession, extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';
import ToastContainer from '@/components/ToastContainer.vue';

defineProps({
  fluid: {
    type: Boolean,
    default: false
  }
});

const router = useRouter();
const toast = useToast();
const user = ref(getStoredUser());
const showPwdModal = ref(false);
const currentPassword = ref('');
const newPassword = ref('');
const savingPwd = ref(false);

function logout() {
  clearAuthSession();
  router.push('/login');
}

async function submitPasswordChange() {
  savingPwd.value = true;
  try {
    await api.post('/auth/change-password', {
      currentPassword: currentPassword.value,
      newPassword: newPassword.value
    });
    toast.success('Đổi mật khẩu sinh viên thành công.');
    currentPassword.value = '';
    newPassword.value = '';
    showPwdModal.value = false;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    savingPwd.value = false;
  }
}
</script>

<template>
  <div>
    <header class="topbar">
      <div style="display: flex; align-items: center; gap: 1.2rem;">
        <router-link to="/contests" class="topbar-brand">
          <div class="topbar-logo">C++</div>
          <div>
            <div style="font-weight: 700; font-size: 0.95rem; line-height: 1.2;">ICPC C/C++ Arena</div>
            <div style="font-size: 0.7rem; color: #94a3b8;">Cổng Thi & Luyện Tập Sinh Viên</div>
          </div>
        </router-link>

        <nav class="topbar-links">
          <router-link to="/contests" class="topbar-link">Phòng Thi & Luyện Tập</router-link>
          <router-link to="/submissions" class="topbar-link">Lịch Sử Nộp Bài</router-link>
        </nav>
      </div>

      <div style="display: flex; align-items: center; gap: 0.65rem; font-size: 0.84rem;">
        <div style="text-align: right; line-height: 1.25;">
          <div style="font-weight: 600; color: #f8fafc;">{{ user?.fullName }}</div>
          <div style="font-size: 0.72rem; color: #94a3b8;">
            <code>{{ user?.userId }}</code> • Lớp {{ user?.className }}
          </div>
        </div>
        <button class="btn btn-secondary btn-sm" @click="showPwdModal = true">Đổi MK</button>
        <button class="btn btn-danger btn-sm" @click="logout">Thoát</button>
      </div>
    </header>

    <main :class="fluid ? 'container-fluid' : 'container'">
      <slot />
    </main>

    <ToastContainer />

    <div v-if="showPwdModal" class="modal-backdrop" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 420px;">
        <h3 style="margin-top: 0; margin-bottom: 0.3rem;">Đổi mật khẩu sinh viên</h3>
        <p style="margin-top: 0; font-size: 0.85rem; color: var(--text-muted);">
          Cập nhật mật khẩu cá nhân để bảo vệ tài khoản thi của bạn.
        </p>
        <form @submit.prevent="submitPasswordChange">
          <div style="margin-bottom: 0.85rem;">
            <label style="display: block; font-weight: 600; font-size: 0.84rem; margin-bottom: 0.3rem;">Mật khẩu hiện tại</label>
            <input v-model="currentPassword" type="password" class="input" required />
          </div>
          <div style="margin-bottom: 1.1rem;">
            <label style="display: block; font-weight: 600; font-size: 0.84rem; margin-bottom: 0.3rem;">Mật khẩu mới (tối thiểu 6 ký tự)</label>
            <input v-model="newPassword" type="password" minlength="6" class="input" required />
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showPwdModal = false">Đóng</button>
            <button type="submit" class="btn btn-primary" :disabled="savingPwd">
              {{ savingPwd ? 'Đang lưu...' : 'Lưu mật khẩu' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
