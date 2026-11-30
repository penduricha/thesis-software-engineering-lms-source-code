<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import api, { clearAuthSession, extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';
import ToastContainer from '@/components/ToastContainer.vue';

const router = useRouter();
const toast = useToast();
const user = ref(getStoredUser());
const navOpen = ref(typeof window !== 'undefined' ? window.innerWidth >= 900 : true);
const acctOpen = ref(false);
const acctWrapRef = ref(null);
const showPwdModal = ref(false);
const currentPassword = ref('');
const newPassword = ref('');
const savingPwd = ref(false);

const initials = computed(() => {
  const name = (user.value?.fullName || 'GV').trim();
  const parts = name.split(/\s+/);
  if (parts.length >= 2) {
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }
  return name.slice(0, 2).toUpperCase();
});

function toggleSidebar() {
  navOpen.value = !navOpen.value;
}

function closeMobileSidebar() {
  if (typeof window !== 'undefined' && window.innerWidth < 900) {
    navOpen.value = false;
  }
}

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
  <div class="shell" :data-nav="navOpen ? 'open' : 'closed'">
    <!-- Sticky Topbar chuẩn UI_Accept_v11 (#004b87) -->
    <header class="topbar">
      <button
        type="button"
        class="topbar__toggle"
        :aria-expanded="navOpen ? 'true' : 'false'"
        aria-label="Mở hoặc thu gọn thanh điều hướng"
        @click="toggleSidebar"
      >
        <span /><span /><span />
      </button>

      <router-link to="/courses" class="logo-link">
        <span class="logo-badge">OJ</span>
        <span class="logo-text">
          <strong>ICPC Judge Studio</strong>
          <span class="d-none d-sm-block">Quản Trị Kỳ Thi &amp; Ngân Hàng Đề C/C++</span>
        </span>
      </router-link>

      <div ref="acctWrapRef" class="acct">
        <button
          type="button"
          class="acct__btn"
          :aria-expanded="acctOpen ? 'true' : 'false'"
          @click="acctOpen = !acctOpen"
        >
          <span class="av">{{ initials }}</span>
          <span class="d-none d-md-inline" style="font-size: 0.85rem; font-weight: 600;">
            {{ user?.fullName || 'Giảng viên' }}
          </span>
          <span class="acct__chev" aria-hidden="true" />
        </button>

        <div v-if="acctOpen" class="acct__menu" role="menu">
          <div class="acct__head">
            <div class="d-flex align-items-center gap-2">
              <span class="av" style="background: var(--primary); color: #fff; width: 2.6rem; height: 2.6rem; font-size: 0.95rem;">
                {{ initials }}
              </span>
              <div style="min-width: 0;">
                <div style="font-weight: 700; font-size: 0.92rem; color: var(--text);">
                  {{ user?.fullName || 'Giảng viên' }}
                </div>
                <div style="font-size: 0.76rem; color: var(--text-muted);">
                  Mã GV: <code>{{ user?.userId }}</code>
                </div>
              </div>
            </div>
          </div>

          <button class="acct__item" role="menuitem" @click="openPwdModal">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <rect x="3" y="11" width="18" height="11" rx="2" />
              <path d="M7 11V7a5 5 0 0 1 10 0v4" />
            </svg>
            Đổi mật khẩu tài khoản
          </button>
          <div class="acct__sep" />
          <button class="acct__item out" role="menuitem" @click="logout">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
              <polyline points="16 17 21 12 16 7" />
              <line x1="21" y1="12" x2="9" y2="12" />
            </svg>
            Đăng xuất
          </button>
        </div>
      </div>
    </header>

    <!-- Collapsible Sidebar chuẩn UI_Accept_v11 -->
    <aside class="sidebar">
      <div>
        <div class="nav-group">Quản lý đào tạo</div>
        <nav>
          <router-link to="/courses" class="nv" @click="closeMobileSidebar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85">
              <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
              <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
            </svg>
            <span>Lớp Học Phần &amp; Kỳ Thi</span>
          </router-link>

          <router-link to="/problems" class="nv" @click="closeMobileSidebar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85">
              <polyline points="16 18 22 12 16 6" />
              <polyline points="8 6 2 12 8 18" />
            </svg>
            <span>Ngân Hàng Đề C/C++</span>
          </router-link>

          <router-link to="/problems/new" class="nv" @click="closeMobileSidebar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85">
              <circle cx="12" cy="12" r="9" />
              <line x1="12" y1="8" x2="12" y2="16" />
              <line x1="8" y1="12" x2="16" y2="12" />
            </svg>
            <span>Soạn Đề Bài Mới</span>
          </router-link>
        </nav>

        <div class="nav-group">Thông tin máy chấm</div>
        <div style="margin: 0.35rem 0.85rem; padding: 0.85rem 0.95rem; border-radius: 10px; background: var(--primary-soft); border: 1px solid var(--primary-border); font-size: 0.78rem; color: var(--text);">
          <div style="font-weight: 700; color: var(--primary); margin-bottom: 0.25rem; display: flex; align-items: center; gap: 0.35rem;">
            <span style="width: 7px; height: 7px; border-radius: 50%; background: var(--success-strong); display: inline-block;" />
            Chuẩn Pure ICPC Judge
          </div>
          <div style="color: var(--text-muted); line-height: 1.45;">
            Biên dịch <code>gcc -std=c11 -O2</code> &amp; <code>g++ -std=c++17 -O2</code>. Chỉ tính Solved khi đạt <strong>100% Test Case</strong>, phạt <strong>+20 phút</strong> mỗi lần nộp sai trước khi AC.
          </div>
        </div>
      </div>

      <div style="padding: 0.75rem 1rem 0; border-top: 1px solid var(--border); font-size: 0.76rem; color: var(--text-muted);">
        <div style="font-weight: 700; color: var(--text);">{{ user?.fullName || 'Giảng viên' }}</div>
        <div>Mã giảng viên: <code>{{ user?.userId }}</code></div>
      </div>
    </aside>

    <div class="scrim" @click="navOpen = false" />

    <div class="content-area">
      <main class="page-wrap">
        <slot />
      </main>
      <footer class="foot-bar">
        Hệ Thống Chấm Bài Lập Trình Thi Đấu C/C++ (Pure ICPC Online Judge) • Dành cho Giảng viên Khoa CNTT
      </footer>
    </div>

    <ToastContainer />

    <!-- Modal Đổi mật khẩu -->
    <div v-if="showPwdModal" class="modal-backdrop-oj" @click.self="showPwdModal = false">
      <div class="modal-panel" style="max-width: 440px;">
        <div class="d-flex justify-content-between align-items-center mb-2 pb-2" style="border-bottom: 1px solid var(--border);">
          <h3 style="margin: 0; font-size: 1.15rem; font-weight: 700;">Đổi mật khẩu tài khoản</h3>
          <button type="button" class="btn btn-sm btn-secondary" @click="showPwdModal = false">✕</button>
        </div>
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
          <div class="d-flex justify-content-end gap-2 mt-3">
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
