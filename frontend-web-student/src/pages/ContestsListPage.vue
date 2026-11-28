<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { useToast } from '@/composables/useToast';

const router = useRouter();
const toast = useToast();
const contests = ref([]);
const mySubmissions = ref([]);
const loading = ref(false);

const activeFilter = ref('ALL');
const searchQuery = ref('');
const passwordTarget = ref(null);
const accessPassword = ref('');
const showRoomPwd = ref(false);
const joining = ref(false);

const typeLabelMap = {
  PRACTICE: 'Luyện tập thường xuyên',
  CONTEST: 'Thi đấu ICPC',
  MIDTERM: 'Kiểm tra Giữa kỳ',
  FINAL: 'Thi Cuối kỳ'
};

const statusLabelMap = {
  RUNNING: '● Đang diễn ra',
  UPCOMING: '◷ Sắp mở',
  ENDED: 'Đã kết thúc'
};

const runningCount = computed(() => contests.value.filter((c) => c.status === 'RUNNING').length);
const joinedCount = computed(() => contests.value.filter((c) => c.joined).length);
const totalAcceptedSubmissions = computed(
  () => mySubmissions.value.filter((s) => s.verdict === 'AC').length
);
const distinctSolvedProblems = computed(() => {
  const s = new Set();
  for (const sub of mySubmissions.value) {
    if (sub.verdict === 'AC') s.add(sub.problemId);
  }
  return s.size;
});

const filteredContests = computed(() => {
  const q = searchQuery.value.trim().toLowerCase();
  return contests.value.filter((c) => {
    const matchTab =
      activeFilter.value === 'ALL' ||
      (activeFilter.value === 'RUNNING' && c.status === 'RUNNING') ||
      (activeFilter.value === 'PRACTICE' && c.contestType === 'PRACTICE') ||
      (activeFilter.value === 'EXAM' && c.contestType !== 'PRACTICE');
    const matchSearch =
      !q ||
      c.title.toLowerCase().includes(q) ||
      (c.courseName || '').toLowerCase().includes(q);
    return matchTab && matchSearch;
  });
});

async function loadContests() {
  loading.value = true;
  try {
    const [contestRes, subRes] = await Promise.all([
      api.get('/contests'),
      api.get('/submissions/me')
    ]);
    contests.value = contestRes.data;
    mySubmissions.value = subRes.data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    loading.value = false;
  }
}

async function enterContest(contest) {
  if (contest.joined) {
    router.push(`/contests/${contest.contestId}/arena`);
    return;
  }
  if (contest.passwordProtected) {
    passwordTarget.value = contest;
    accessPassword.value = '';
    showRoomPwd.value = false;
    return;
  }
  await joinContestRequest(contest.contestId, '');
}

async function joinContestRequest(contestId, pwd) {
  joining.value = true;
  try {
    await api.post(`/contests/${contestId}/join`, { accessPassword: pwd });
    passwordTarget.value = null;
    toast.success('Đã xác nhận vào phòng thi thành công.');
    router.push(`/contests/${contestId}/arena`);
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    joining.value = false;
  }
}

onMounted(loadContests);
</script>

<template>
  <StudentLayout>
    <div class="page-head">
      <div>
        <h1 class="page-title">Phòng Thi &amp; Luyện Tập Lập Trình C/C++</h1>
        <p class="page-sub">
          Chấm bài tự động bằng <code>gcc -std=c11 -O2</code> &amp; <code>g++ -std=c++17 -O2</code> • Xếp hạng theo chuẩn Pure ICPC (AC 100% bộ kiểm thử)
        </p>
      </div>
      <button class="btn btn-secondary" :disabled="loading" @click="loadContests">
        ↻ Làm mới danh sách
      </button>
    </div>

    <!-- 4 Thẻ thống kê KPI cá nhân theo chuẩn UI_Accept_v11 -->
    <div class="stat-grid">
      <div class="stat-tile">
        <div class="stat-tile__label">Phòng thi đang mở</div>
        <div class="stat-tile__value">{{ runningCount }}</div>
        <div class="stat-tile__sub">Sẵn sàng vào làm bài ngay</div>
      </div>
      <div class="stat-tile st-success">
        <div class="stat-tile__label">Bài toán đã đạt AC</div>
        <div class="stat-tile__value">{{ distinctSolvedProblems }}</div>
        <div class="stat-tile__sub">{{ totalAcceptedSubmissions }} lượt nộp Accepted</div>
      </div>
      <div class="stat-tile st-warning">
        <div class="stat-tile__label">Phòng đã tham gia</div>
        <div class="stat-tile__value">{{ joinedCount }}</div>
        <div class="stat-tile__sub">Tự động lưu nháp mã nguồn</div>
      </div>
      <div class="stat-tile st-danger">
        <div class="stat-tile__label">Tổng lượt nộp bài</div>
        <div class="stat-tile__value">{{ mySubmissions.length }}</div>
        <div class="stat-tile__sub">Lưu trữ đầy đủ lịch sử code</div>
      </div>
    </div>

    <!-- Thanh Lọc Chip + Tìm kiếm kiểu UI_Accept_v11 & LeetCode -->
    <div class="card" style="padding: 0.9rem 1.15rem;">
      <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
        <div class="chip-bar">
          <button class="chip" :class="{ active: activeFilter === 'ALL' }" @click="activeFilter = 'ALL'">
            Tất cả ({{ contests.length }})
          </button>
          <button class="chip" :class="{ active: activeFilter === 'RUNNING' }" @click="activeFilter = 'RUNNING'">
            🟢 Đang diễn ra ({{ runningCount }})
          </button>
          <button class="chip" :class="{ active: activeFilter === 'PRACTICE' }" @click="activeFilter = 'PRACTICE'">
            📘 Luyện tập thường xuyên
          </button>
          <button class="chip" :class="{ active: activeFilter === 'EXAM' }" @click="activeFilter = 'EXAM'">
            🏆 Kỳ thi / Kiểm tra ICPC
          </button>
        </div>

        <div style="min-width: 240px; flex: 0 1 300px;">
          <input
            v-model="searchQuery"
            class="input"
            placeholder="Tìm theo tên kỳ thi hoặc lớp học phần..."
          />
        </div>
      </div>
    </div>

    <!-- Danh sách Kỳ Thi / Luyện Tập -->
    <div v-if="loading" class="empty-box">
      <div class="spinner-border text-primary spinner-border-sm" role="status" />
      <span>Đang tải danh sách kỳ thi...</span>
    </div>

    <div v-else-if="filteredContests.length === 0" class="empty-box">
      <strong>Không tìm thấy phòng thi nào khớp bộ lọc hiện tại</strong>
      <span>Hãy thử chọn lại bộ lọc "Tất cả" hoặc xóa từ khóa tìm kiếm.</span>
    </div>

    <div v-else class="d-flex flex-column gap-3">
      <article
        v-for="c in filteredContests"
        :key="c.contestId"
        class="qrow"
        :class="`qrow--${c.status.toLowerCase()}`"
      >
        <div class="d-flex justify-content-between align-items-start flex-wrap gap-3">
          <div style="flex: 1 1 24rem; min-width: 0;">
            <div class="d-flex flex-wrap align-items-center gap-2 mb-1">
              <span class="badge" :class="`badge-${c.status}`">
                {{ statusLabelMap[c.status] || c.status }}
              </span>
              <span class="b b-code">
                {{ typeLabelMap[c.contestType] || c.contestType }}
              </span>
              <span v-if="c.passwordProtected" class="badge verdict-TLE">
                🔒 Có mật khẩu phòng thi
              </span>
              <span v-if="c.joined" class="badge verdict-AC">
                ✓ Đã tham gia
              </span>
            </div>

            <h3 style="margin: 0.35rem 0 0.25rem; font-size: 1.16rem; font-weight: 700; color: var(--text);">
              {{ c.title }}
            </h3>
            <p v-if="c.description" style="margin: 0 0 0.65rem; font-size: 0.88rem; color: var(--text-muted);">
              {{ c.description }}
            </p>

            <div class="d-flex flex-wrap align-items-center gap-3" style="font-size: 0.82rem; color: var(--text-secondary);">
              <span>📚 Học phần: <strong>{{ c.courseName }}</strong></span>
              <span>🧩 Số bài toán: <strong>{{ c.problemCount }} bài</strong></span>
              <span>⏱ Thời lượng: <strong>{{ c.durationMinutes }} phút</strong></span>
              <span>⚖ Phạt sai ICPC: <strong>+{{ c.penaltyMinutes }}p</strong></span>
              <span>
                💻 Ngôn ngữ:
                <code v-if="c.allowC">C11</code>
                <template v-if="c.allowC && c.allowCpp"> / </template>
                <code v-if="c.allowCpp">C++17</code>
              </span>
            </div>
          </div>

          <div class="d-flex flex-wrap align-items-center gap-2" style="align-self: center;">
            <router-link :to="`/contests/${c.contestId}/scoreboard`" class="btn btn-secondary">
              🏆 Bảng Xếp Hạng
            </router-link>
            <button
              type="button"
              class="btn"
              :class="c.status === 'RUNNING' ? 'btn-primary' : 'btn-secondary'"
              :disabled="c.status === 'UPCOMING'"
              @click="enterContest(c)"
            >
              <template v-if="c.status === 'UPCOMING'">Chưa đến giờ mở</template>
              <template v-else-if="c.joined">▶ Tiếp tục làm bài</template>
              <template v-else-if="c.passwordProtected">🔑 Nhập mã vào thi</template>
              <template v-else>▶ Vào phòng làm bài</template>
            </button>
          </div>
        </div>
      </article>
    </div>

    <!-- Modal Nhập Mật Khẩu Phòng Thi (Chuẩn Modal UI_Accept_v11) -->
    <div v-if="passwordTarget" class="modal-backdrop-oj" @click.self="passwordTarget = null">
      <div class="modal-panel" style="max-width: 440px;">
        <div class="d-flex justify-content-between align-items-center mb-2 pb-2" style="border-bottom: 1px solid var(--border);">
          <h3 style="margin: 0; font-size: 1.15rem; font-weight: 700;">Mở khóa Phòng Thi ICPC</h3>
          <button type="button" class="btn btn-sm btn-secondary" @click="passwordTarget = null">✕</button>
        </div>
        <p style="margin: 0 0 1rem; font-size: 0.88rem; color: var(--text-muted);">
          Nhập mật khẩu do giảng viên cung cấp trên lớp để bắt đầu tính giờ cho kỳ thi
          <strong>"{{ passwordTarget.title }}"</strong>.
        </p>

        <form @submit.prevent="joinContestRequest(passwordTarget.contestId, accessPassword)">
          <div class="mb-3">
            <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.35rem;">
              Mật khẩu truy cập phòng thi
            </label>
            <div class="d-flex gap-2">
              <input
                v-model="accessPassword"
                :type="showRoomPwd ? 'text' : 'password'"
                class="input mono"
                placeholder="Ví dụ: ICPC2026"
                required
                autofocus
              />
              <button type="button" class="btn btn-secondary" @click="showRoomPwd = !showRoomPwd">
                {{ showRoomPwd ? 'Ẩn' : 'Hiện' }}
              </button>
            </div>
          </div>

          <div class="d-flex justify-content-end gap-2 mt-3">
            <button type="button" class="btn btn-secondary" @click="passwordTarget = null">Hủy</button>
            <button type="submit" class="btn btn-primary" :disabled="joining">
              {{ joining ? 'Đang xác thực...' : 'Xác nhận vào thi' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </StudentLayout>
</template>
