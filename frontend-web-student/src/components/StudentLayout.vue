<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { clearAuthSession, extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';
import ToastContainer from '@/components/ToastContainer.vue';

defineProps({
  fluid: {
    type: Boolean,
    default: false
  },
  ideMode: {
    type: Boolean,
    default: false
  }
});

const router = useRouter();
const toast = useToast();
const user = ref(getStoredUser());
const acctOpen = ref(false);
const acctWrapRef = ref(null);
const showPwdModal = ref(false);
const showKbdModal = ref(false);
const currentPassword = ref('');
const newPassword = ref('');
const savingPwd = ref(false);

const initials = computed(() => {
  const name = (user.value?.fullName || 'SV').trim();
  const parts = name.split(/\s+/);
  if (parts.length >= 2) {
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }
  return name.slice(0, 2).toUpperCase();
});

function handleOutsideClick(e) {
  if (acctOpen.value && acctWrapRef.value && !acctWrapRef.value.contains(e.target)) {
    acctOpen.value = false;
  }
}

onMounted(() => document.addEventListener('click', handleOutsideClick));
onBeforeUnmount(() => document.removeEventListener('click', handleOutsideClick));

function logout() {
  acctOpen.value = false;
  clearAuthSession();
  router.push('/login');
}

function openPwdModal() {
  acctOpen.value = false;
  showPwdModal.value = true;
}

function openKbdModal() {
  acctOpen.value = false;
  showKbdModal.value = true;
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
    <header class="oj-topbar">
      <div class="d-flex align-items-center gap-3">
        <router-link to="/contests" class="logo-link">
          <span class="logo-badge">C++</span>
          <span class="logo-text">
            <strong>ICPC C/C++ Arena</strong>
            <span class="d-none d-sm-block">Cổng Thi &amp; Luyện Tập Lập Trình Thi Đấu</span>
          </span>
        </router-link>

        <nav class="topbar-nav">
          <router-link to="/contests" class="topbar-nav-link">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M8 21h8M12 17v4M7 4h10l1 6a6 6 0 0 1-12 0l1-6z" />
            </svg>
            <span>Phòng Thi &amp; Luyện Tập</span>
          </router-link>
          <router-link to="/submissions" class="topbar-nav-link">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="16 18 22 12 16 6" />
              <polyline points="8 6 2 12 8 18" />
            </svg>
            <span>Lịch Sử Nộp Bài</span>
          </router-link>
        </nav>
      </div>

      <div ref="acctWrapRef" class="acct">
        <button
          type="button"
          class="acct__btn"
          :aria-expanded="acctOpen ? 'true' : 'false'"
          @click="acctOpen = !acctOpen"
        >
          <span class="av">{{ initials }}</span>
          <span class="d-none d-md-inline" style="font-size: 0.84rem; font-weight: 600; max-width: 11rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
            {{ user?.fullName }}
          </span>
          <span class="acct__chev" aria-hidden="true" />
        </button>

        <div v-if="acctOpen" class="acct__menu" role="menu">
          <div class="acct__head">
            <div class="d-flex align-items-center gap-2">
              <span class="av" style="background: var(--primary); color: #fff; width: 2.55rem; height: 2.55rem; font-size: 0.95rem;">
                {{ initials }}
              </span>
              <div style="min-width: 0;">
                <div style="font-weight: 700; font-size: 0.92rem; color: var(--text);">
                  {{ user?.fullName }}
                </div>
                <div style="font-size: 0.76rem; color: var(--text-muted);">
                  MSSV: <code>{{ user?.userId }}</code> • Lớp {{ user?.className }}
                </div>
              </div>
            </div>
          </div>

          <button class="acct__item" role="menuitem" @click="openKbdModal">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <rect x="2" y="4" width="20" height="16" rx="2" />
              <path d="M6 8h.01M10 8h.01M14 8h.01M18 8h.01M8 12h.01M12 12h.01M16 12h.01M7 16h10" />
            </svg>
            Phím tắt Phòng Thi IDE
          </button>
          <button class="acct__item" role="menuitem" @click="openPwdModal">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <rect x="3" y="11" width="18" height="11" rx="2" />
              <path d="M7 11V7a5 5 0 0 1 10 0v4" />
            </svg>
            Đổi mật khẩu cá nhân
          </button>
          <div class="acct__sep" />
          <button class="acct__item out" role="menuitem" @click="logout">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
              <polyline points="16 17 21 12 16 7" />
              <line x1="21" y1="12" x2="9" y2="12" />
            </svg>
            Đăng xuất khỏi hệ thống
          </button>
        </div>
      </div>
    </header>

    <main v-if="ideMode">
      <slot />
    </main>
    <main v-else class="oj-page" :style="fluid ? 'max-width: 100%;' : ''">
      <slot />
    </main>

    <ToastContainer />

    <!-- Hộp thoại Phím tắt IDE -->
    <div v-if="showKbdModal" class="modal-backdrop-oj" @click.self="showKbdModal = false">
      <div class="modal-panel" style="max-width: 460px;">
        <div class="d-flex justify-content-between align-items-center mb-3 pb-2" style="border-bottom: 1px solid var(--border);">
          <h3 style="margin: 0; font-size: 1.12rem; font-weight: 700;">Phím tắt Phòng Thi ICPC IDE</h3>
          <button class="btn btn-sm btn-secondary" @click="showKbdModal = false">✕</button>
        </div>
        <div class="d-flex flex-column gap-2" style="font-size: 0.88rem;">
          <div class="d-flex justify-content-between align-items-center py-1">
            <span>Chạy thử với Testcase đang chọn</span>
            <span><kbd>Ctrl</kbd> + <kbd>Enter</kbd></span>
          </div>
          <div class="d-flex justify-content-between align-items-center py-1">
            <span>Nộp bài chấm ICPC chính thức</span>
            <span><kbd>Ctrl</kbd> + <kbd>Shift</kbd> + <kbd>Enter</kbd></span>
          </div>
          <div class="d-flex justify-content-between align-items-center py-1">
            <span>Thụt lề khối mã C/C++ trong Editor</span>
            <span><kbd>Tab</kbd> / <kbd>Shift</kbd> + <kbd>Tab</kbd></span>
          </div>
          <div class="d-flex justify-content-between align-items-center py-1">
            <span>Tự động lưu nháp trên máy chủ</span>
            <span class="badge verdict-AC">Tự động sau 1.4s</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Hộp thoại Đổi mật khẩu -->
    <div v-if="showPwdModal" class="modal-backdrop-oj" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 440px;">
        <div class="d-flex justify-content-between align-items-center mb-2 pb-2" style="border-bottom: 1px solid var(--border);">
          <h3 style="margin: 0; font-size: 1.15rem; font-weight: 700;">Đổi mật khẩu sinh viên</h3>
          <button type="button" class="btn btn-sm btn-secondary" @click="showPwdModal = false">✕</button>
        </div>
        <p style="margin-top: 0; font-size: 0.86rem; color: var(--text-muted);">
          Mật khẩu mới được mã hóa BCrypt an toàn trên hệ thống.
        </p>
        <form @submit.prevent="submitPasswordChange">
          <div class="mb-3">
            <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.3rem;">Mật khẩu hiện tại</label>
            <input v-model="currentPassword" type="password" class="input" required />
          </div>
          <div class="mb-3">
            <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.3rem;">Mật khẩu mới (tối thiểu 6 ký tự)</label>
            <input v-model="newPassword" type="password" minlength="6" class="input" required />
          </div>
          <div class="d-flex justify-content-end gap-2 mt-3">
            <button type="button" class="btn btn-secondary" @click="showPwdModal = false">Đóng</button>
            <button type="submit" class="btn btn-primary" :disabled="savingPwd">
              {{ savingPwd ? 'Đang lưu...' : 'Cập nhật mật khẩu' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
