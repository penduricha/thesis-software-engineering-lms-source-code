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
const passwordTarget = ref(null);
const accessPassword = ref('');
const showRoomPwd = ref(false);
const joining = ref(false);

const runningCount = computed(() => contests.value.filter((c) => c.status === 'RUNNING').length);
const joinedCount = computed(() => contests.value.filter((c) => c.joined).length);
const totalAcceptedSubmissions = computed(() => mySubmissions.value.filter((s) => s.verdict === 'AC').length);

const filteredContests = computed(() => {
  if (activeFilter.value === 'RUNNING') return contests.value.filter((c) => c.status === 'RUNNING');
  if (activeFilter.value === 'PRACTICE') return contests.value.filter((c) => c.contestType === 'PRACTICE');
  if (activeFilter.value === 'EXAM') return contests.value.filter((c) => c.contestType !== 'PRACTICE');
  return contests.value;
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
    <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.25rem; flex-wrap: wrap;">
      <div>
        <h1 style="margin: 0 0 0.2rem; font-size: 1.5rem; letter-spacing: -0.02em;">
          Phòng Thi & Luyện Tập Lập Trình C/C++
        </h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Chấm tự động bằng <code>gcc -std=c11</code> & <code>g++ -std=c++17</code> • Áp dụng quy tắc Pure ICPC (AC 100% test cases)
        </div>
      </div>

      <div class="segmented-tabs">
        <button class="seg-btn" :class="{ active: activeFilter === 'ALL' }" @click="activeFilter = 'ALL'">
          Tất cả ({{ contests.length }})
        </button>
        <button class="seg-btn" :class="{ active: activeFilter === 'RUNNING' }" @click="activeFilter = 'RUNNING'">
          Đang mở ({{ runningCount }})
        </button>
        <button class="seg-btn" :class="{ active: activeFilter === 'PRACTICE' }" @click="activeFilter = 'PRACTICE'">
          Luyện tập
        </button>
        <button class="seg-btn" :class="{ active: activeFilter === 'EXAM' }" @click="activeFilter = 'EXAM'">
          Thi / Kiểm tra
        </button>
      </div>
    </div>

    <!-- KPI Cá nhân -->
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Phòng thi đang diễn ra</div>
        <div class="kpi-value" style="color: var(--primary);">{{ runningCount }}</div>
        <div class="kpi-meta">Sẵn sàng vào làm bài ngay</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Phòng thi bạn đã tham gia</div>
        <div class="kpi-value">{{ joinedCount }}</div>
        <div class="kpi-meta">Tự động lưu nháp mã nguồn</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Tổng lượt nộp đạt AC</div>
        <div class="kpi-value" style="color: var(--success);">{{ totalAcceptedSubmissions }}</div>
        <div class="kpi-meta">Trên tổng số {{ mySubmissions.length }} lượt nộp của bạn</div>
      </div>
    </div>

    <div v-if="loading" class="card">Đang tải danh sách kỳ thi của lớp bạn...</div>

    <div v-else-if="filteredContests.length === 0" class="card empty-state">
      <h3 style="margin: 0 0 0.3rem; color: var(--text-main);">Không có phòng thi nào trong mục này</h3>
      <div>Hãy chuyển sang tab "Tất cả" để xem toàn bộ lịch thi của lớp học phần.</div>
    </div>

    <div v-else>
      <div v-for="c in filteredContests" :key="c.contestId" class="card card-interactive">
        <div style="display: flex; justify-content: space-between; align-items: center; gap: 1.25rem; flex-wrap: wrap;">
          <div style="flex: 1; min-width: 280px;">
            <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.45rem; flex-wrap: wrap;">
              <span class="badge" :class="`badge-${c.status}`">
                {{ c.status === 'RUNNING' ? '● Đang mở' : c.status }}
              </span>
              <span class="badge badge-ENDED">{{ c.contestType }}</span>
              <span style="font-size: 0.83rem; color: var(--text-secondary); font-weight: 500;">
                {{ c.courseName }} • Lớp <strong>{{ c.className }}</strong>
              </span>
              <span v-if="c.passwordProtected && !c.joined" class="badge badge-MEDIUM">
                🔒 Có mật khẩu phòng
              </span>
              <span v-if="c.joined" class="badge verdict-AC">
                ✓ Đã ghi danh
              </span>
            </div>

            <h3 style="margin: 0.2rem 0 0.5rem; font-size: 1.18rem; letter-spacing: -0.01em;">
              {{ c.title }}
            </h3>

            <div style="display: flex; gap: 1.1rem; flex-wrap: wrap; font-size: 0.84rem; color: var(--text-muted);">
              <span>📅 {{ c.startTime.replace('T', ' ').slice(0, 16) }} → {{ c.endTime.replace('T', ' ').slice(0, 16) }}</span>
              <span>⏱ Thời lượng: <strong>{{ c.durationMinutes }} phút</strong></span>
              <span>📝 Đề gồm: <strong>{{ c.problemCount }} bài</strong></span>
              <span>⚖ Phạt ICPC: <strong>+{{ c.penaltyMinutes }}p/lần sai</strong></span>
            </div>
          </div>

          <div style="display: flex; gap: 0.6rem; align-items: center;">
            <router-link :to="`/contests/${c.contestId}/scoreboard`" class="btn btn-secondary">
              Bảng Xếp Hạng
            </router-link>
            <button
              class="btn btn-primary"
              :disabled="c.status !== 'RUNNING'"
              @click="enterContest(c)"
            >
              {{ c.joined ? 'Tiếp Tục Làm Bài →' : 'Vào Phòng Thi →' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Nhập mật khẩu phòng thi -->
    <div v-if="passwordTarget" class="modal-backdrop" @click.self="passwordTarget = null">
      <div class="modal-panel" style="max-width: 430px;">
        <h3 style="margin-top: 0; margin-bottom: 0.25rem;">Mở khóa phòng thi ICPC</h3>
        <p style="font-size: 0.88rem; color: var(--text-muted); margin-top: 0; margin-bottom: 1.1rem;">
          Kỳ thi <strong>{{ passwordTarget.title }}</strong> yêu cầu mật khẩu từ giảng viên coi thi.
        </p>
        <form @submit.prevent="joinContestRequest(passwordTarget.contestId, accessPassword)">
          <div style="margin-bottom: 1rem; position: relative;">
            <input
              v-model="accessPassword"
              :type="showRoomPwd ? 'text' : 'password'"
              class="input"
              style="padding-right: 4.5rem;"
              placeholder="Nhập mật khẩu phòng (VD: ICPC2026)"
              autofocus
              required
            />
            <button
              type="button"
              style="position: absolute; right: 0.55rem; top: 50%; transform: translateY(-50%); background: transparent; border: none; color: var(--primary); font-size: 0.78rem; font-weight: 600; cursor: pointer;"
              @click="showRoomPwd = !showRoomPwd"
            >
              {{ showRoomPwd ? 'Ẩn' : 'Hiện' }}
            </button>
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="passwordTarget = null">Hủy</button>
            <button type="submit" class="btn btn-primary" :disabled="joining">
              {{ joining ? 'Đang kiểm tra...' : 'Mở khóa & Vào thi' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </StudentLayout>
</template>
