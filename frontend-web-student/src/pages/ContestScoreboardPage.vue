<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';

const route = useRoute();
const toast = useToast();
const contestId = computed(() => Number(route.params.contestId));
const currentUser = getStoredUser();

const scoreboard = ref(null);
const searchStudent = ref('');
let timer = null;

const myStandingRow = computed(() =>
  (scoreboard.value?.rows || []).find((r) => r.studentId === currentUser?.userId) || null
);

const filteredRows = computed(() => {
  const rows = scoreboard.value?.rows || [];
  const q = searchStudent.value.trim().toLowerCase();
  if (!q) return rows;
  return rows.filter(
    (r) => r.studentId.toLowerCase().includes(q) || r.studentName.toLowerCase().includes(q)
  );
});

async function fetchScoreboard() {
  try {
    const { data } = await api.get(`/contests/${contestId.value}/scoreboard`);
    scoreboard.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function cellClass(cell) {
  if (cell.solved && cell.firstToSolve) return 'icpc-cell icpc-first';
  if (cell.solved) return 'icpc-cell icpc-ac';
  if (cell.attempts > 0) return 'icpc-cell icpc-wa';
  return 'icpc-cell';
}

function cellText(cell) {
  if (!cell.solved) return cell.attempts > 0 ? `-${cell.attempts}` : '·';
  return cell.wrongAttemptsBeforeAc > 0 ? `+${cell.wrongAttemptsBeforeAc}` : '+';
}

onMounted(() => {
  fetchScoreboard();
  timer = setInterval(fetchScoreboard, 12000);
});

onBeforeUnmount(() => {
  if (timer) clearInterval(timer);
});
</script>

<template>
  <StudentLayout>
    <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 1.15rem; flex-wrap: wrap; gap: 0.75rem;">
      <div>
        <h1 style="margin: 0 0 0.2rem; font-size: 1.45rem; letter-spacing: -0.02em;">
          🏆 Bảng Xếp Hạng ICPC — {{ scoreboard?.contestTitle || '...' }}
        </h1>
        <div style="font-size: 0.87rem; color: var(--text-muted);">
          ● Tự động cập nhật mỗi 12 giây • Ưu tiên số bài <code>AC</code> giảm dần → Tổng thời gian phạt tăng dần (+{{ scoreboard?.penaltyMinutesPerWrongAttempt || 20 }} phút/lần sai trước AC)
        </div>
      </div>
      <div style="display: flex; gap: 0.5rem;">
        <router-link :to="`/contests/${contestId}/arena`" class="btn btn-primary">
          ← Quay lại Phòng Thi
        </router-link>
        <button class="btn btn-secondary" @click="fetchScoreboard">↻ Làm mới</button>
      </div>
    </div>

    <!-- Thẻ vị trí hiện tại của chính sinh viên đang đăng nhập -->
    <div v-if="myStandingRow" class="card" style="background: linear-gradient(90deg, #eff6ff 0%, #ffffff 100%); border-color: #93c5fd; padding: 0.95rem 1.25rem;">
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
        <div>
          <div style="font-size: 0.75rem; font-weight: 700; text-transform: uppercase; color: var(--primary);">
            Thành tích hiện tại của bạn
          </div>
          <div style="font-size: 1.05rem; font-weight: 700;">
            Hạng #{{ myStandingRow.rank }} — {{ myStandingRow.studentName }} (<code>{{ myStandingRow.studentId }}</code>)
          </div>
        </div>
        <div style="display: flex; gap: 1.5rem;">
          <div>
            <span style="font-size: 0.78rem; color: var(--text-muted);">Số bài giải đúng:</span>
            <strong style="font-size: 1.15rem; color: var(--success); margin-left: 0.35rem;">{{ myStandingRow.solvedCount }}</strong>
          </div>
          <div>
            <span style="font-size: 0.78rem; color: var(--text-muted);">Tổng Penalty:</span>
            <strong style="font-size: 1.15rem; font-family: var(--font-mono); margin-left: 0.35rem;">{{ myStandingRow.totalPenaltyMinutes }} phút</strong>
          </div>
        </div>
      </div>
    </div>

    <!-- Thanh tìm kiếm & Chú giải huy hiệu ICPC -->
    <div style="display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: 0.85rem; flex-wrap: wrap;">
      <div style="min-width: 260px; flex: 0 1 320px;">
        <input v-model="searchStudent" class="input" placeholder="Tìm nhanh theo MSSV hoặc tên thí sinh..." />
      </div>
      <div style="display: flex; gap: 0.5rem; flex-wrap: wrap; font-size: 0.76rem;">
        <span class="badge" style="background: #15803d; color: #fff;">★ First to Solve</span>
        <span class="badge verdict-AC">+k : Đã đạt AC</span>
        <span class="badge verdict-WA">-k : Chưa đạt AC</span>
      </div>
    </div>

    <div v-if="scoreboard" class="card" style="padding: 0;">
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th style="width: 68px; text-align: center;">Hạng</th>
              <th>MSSV</th>
              <th>Họ và tên thí sinh</th>
              <th style="text-align: center;">Solved</th>
              <th style="text-align: center;">Penalty</th>
              <th v-for="p in scoreboard.problems" :key="p.problemId" style="text-align: center;">
                <div style="font-size: 0.85rem; color: var(--text-main);"><strong>Bài {{ p.problemLabel }}</strong></div>
                <div style="font-size: 0.68rem; font-weight: 500; text-transform: none;">{{ p.acceptedCount }}/{{ p.totalSubmissions }} AC</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="row in filteredRows"
              :key="row.studentId"
              :style="row.studentId === currentUser?.userId ? 'background: #eff6ff;' : ''"
            >
              <td style="text-align: center;"><strong>#{{ row.rank }}</strong></td>
              <td><code>{{ row.studentId }}</code></td>
              <td>
                <strong>{{ row.studentName }}</strong>
                <span v-if="row.studentId === currentUser?.userId" class="badge verdict-AC" style="margin-left: 6px;">Bạn</span>
              </td>
              <td style="text-align: center; font-size: 0.98rem;"><strong>{{ row.solvedCount }}</strong></td>
              <td style="text-align: center; font-family: var(--font-mono);">{{ row.totalPenaltyMinutes }}</td>
              <td v-for="cell in row.problemCells" :key="cell.problemId" :class="cellClass(cell)">
                <span>{{ cell.firstToSolve ? '★ ' : '' }}{{ cellText(cell) }}</span>
                <span v-if="cell.solved" class="icpc-sub">{{ cell.solvedMinute }}p</span>
              </td>
            </tr>
            <tr v-if="filteredRows.length === 0">
              <td :colspan="5 + scoreboard.problems.length" class="empty-state">
                Không tìm thấy thí sinh phù hợp trên bảng xếp hạng.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </StudentLayout>
</template>
