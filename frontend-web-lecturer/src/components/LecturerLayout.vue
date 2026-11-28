<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { clearAuthSession, extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';
import ToastContainer from '@/components/ToastContainer.vue';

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
    toast.success('Đã cập nhật mật khẩu giảng viên thành công.');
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
  <div class="app-shell">
    <aside class="sidebar">
      <div>
        <div class="brand-box">
          <div class="brand-mark">C++</div>
          <div>
            <div class="brand-title">ICPC Judge Studio</div>
            <div class="brand-sub">Hệ thống Quản trị Giảng viên</div>
          </div>
        </div>

        <div class="nav-section-label">Điều hướng chính</div>
        <nav>
          <router-link to="/courses" class="nav-link">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
              <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
            </svg>
            <span>Lớp Học Phần & Kỳ Thi</span>
          </router-link>

          <router-link to="/problems" class="nav-link">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="16 18 22 12 16 6" />
              <polyline points="8 6 2 12 8 18" />
            </svg>
            <span>Ngân Hàng Bài Tập C/C++</span>
          </router-link>
        </nav>

        <div style="margin-top: 1.5rem; padding: 0.75rem 0.85rem; border-radius: 10px; background: rgba(37, 99, 235, 0.12); border: 1px solid rgba(96, 165, 250, 0.2); font-size: 0.77rem; color: #bfdbfe;">
          <div style="font-weight: 700; margin-bottom: 0.2rem; color: #93c5fd;">Chuẩn chấm Pure ICPC</div>
          <div>Trình biên dịch <code>gcc -std=c11</code> & <code>g++ -std=c++17</code> • AC 100% test • Penalty +20p</div>
        </div>
      </div>

      <div class="sidebar-profile">
        <div style="display: flex; align-items: center; gap: 0.65rem; margin-bottom: 0.8rem;">
          <div style="width: 34px; height: 34px; border-radius: 50%; background: #1e293b; border: 1px solid #334155; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 0.85rem; color: #93c5fd;">
            {{ (user?.fullName || 'GV').slice(0, 2).toUpperCase() }}
          </div>
          <div style="min-width: 0;">
            <div style="font-size: 0.86rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
              {{ user?.fullName || 'Giảng viên' }}
            </div>
            <div style="font-size: 0.74rem; color: #94a3b8;">
              Mã GV: <code>{{ user?.userId }}</code>
            </div>
          </div>
        </div>

        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 0.45rem;">
          <button class="btn btn-secondary btn-sm" @click="showPwdModal = true">Đổi MK</button>
          <button class="btn btn-danger btn-sm" @click="logout">Đăng xuất</button>
        </div>
      </div>
    </aside>

    <main class="main-area">
      <slot />
    </main>

    <ToastContainer />

    <div v-if="showPwdModal" class="modal-backdrop" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 430px;">
        <h3 style="margin-top: 0; margin-bottom: 0.3rem;">Đổi mật khẩu tài khoản</h3>
        <p style="margin-top: 0; color: var(--text-muted); font-size: 0.86rem;">
          Mật khẩu mới sẽ được mã hóa an toàn bằng thuật toán BCrypt.
        </p>
        <form @submit.prevent="submitPasswordChange">
          <div class="form-group">
            <label>Mật khẩu hiện tại</label>
            <input v-model="currentPassword" type="password" class="input" required />
          </div>
          <div class="form-group">
            <label>Mật khẩu mới (tối thiểu 6 ký tự)</label>
            <input v-model="newPassword" type="password" class="input" minlength="6" required />
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.55rem; margin-top: 1.2rem;">
            <button type="button" class="btn btn-secondary" @click="showPwdModal = false">Hủy</button>
            <button type="submit" class="btn btn-primary" :disabled="savingPwd">
              {{ savingPwd ? 'Đang lưu...' : 'Cập nhật mật khẩu' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
