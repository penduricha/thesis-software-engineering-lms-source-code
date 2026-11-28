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

const myStandingRow = computed(
  () => (scoreboard.value?.rows || []).find((r) => r.studentId === currentUser?.userId) || null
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
  if (cell.solved && cell.firstToSolve) return 'icpc-cell-first';
  if (cell.solved) return 'icpc-cell-ac';
  if (cell.attempts > 0) return 'icpc-cell-wa';
  return '';
}

function cellText(cell) {
  if (!cell.solved) return cell.attempts > 0 ? `-${cell.attempts}` : '·';
  return cell.wrongAttemptsBeforeAc > 0 ? `+${cell.wrongAttemptsBeforeAc}` : '+';
}

function rankMedal(rank) {
  if (rank === 1) return '🥇 #1';
  if (rank === 2) return '🥈 #2';
  if (rank === 3) return '🥉 #3';
  return `#${rank}`;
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
    <div class="crumb-bar">
      <router-link to="/contests">Phòng Thi &amp; Luyện Tập</router-link>
      <span>/</span>
      <router-link :to="`/contests/${contestId}/arena`">{{ scoreboard?.contestTitle || `Kỳ thi #${contestId}` }}</router-link>
      <span>/</span>
      <span>Bảng Xếp Hạng ICPC</span>
    </div>

    <div class="page-head">
      <div>
        <h1 class="page-title">🏆 Bảng Xếp Hạng ICPC — {{ scoreboard?.contestTitle || '...' }}</h1>
        <p class="page-sub">
          ● Tự động đồng bộ mỗi 12 giây • Xếp hạng theo số bài <code>AC</code> giảm dần → Tổng thời gian phạt tăng dần (+{{ scoreboard?.penaltyMinutesPerWrongAttempt || 20 }} phút/lần sai trước AC)
        </p>
      </div>
      <div class="d-flex gap-2">
        <router-link :to="`/contests/${contestId}/arena`" class="btn btn-primary">
          ← Quay lại Phòng Code
        </router-link>
        <button class="btn btn-secondary" @click="fetchScoreboard">↻ Cập nhật</button>
      </div>
    </div>

    <!-- Thẻ vị trí hiện tại của thí sinh theo style .icard UI_Accept_v11 -->
    <div v-if="myStandingRow" class="icard mb-3" style="background: linear-gradient(135deg, var(--primary-soft) 0%, var(--surface) 75%);">
      <div class="d-flex justify-content-between align-items-center flex-wrap gap-3">
        <div>
          <div style="font-size: 0.74rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.05em; color: var(--primary);">
            Vị trí hiện tại của bạn trên Bảng Xếp Hạng
          </div>
          <div style="font-size: 1.15rem; font-weight: 800; color: var(--text);">
            {{ rankMedal(myStandingRow.rank) }} — {{ myStandingRow.studentName }}
            <code style="font-size: 0.85rem; color: var(--text-muted);">({{ myStandingRow.studentId }})</code>
          </div>
        </div>
        <div class="d-flex gap-4">
          <div>
            <div style="font-size: 0.76rem; color: var(--text-muted);">Số bài đạt AC</div>
            <div style="font-size: 1.35rem; font-weight: 800; color: var(--success-strong);">
              {{ myStandingRow.solvedCount }} / {{ scoreboard?.problemLabels?.length || 0 }}
            </div>
          </div>
          <div>
            <div style="font-size: 0.76rem; color: var(--text-muted);">Tổng thời gian phạt</div>
            <div style="font-size: 1.35rem; font-weight: 800; font-family: var(--font-mono);">
              {{ myStandingRow.totalPenaltyMinutes }} phút
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Thanh tìm kiếm & chú giải huy hiệu ICPC -->
    <div class="card" style="padding: 0.85rem 1.1rem;">
      <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
        <div style="min-width: 260px; flex: 0 1 340px;">
          <input
            v-model="searchStudent"
            class="input"
            placeholder="Tìm nhanh theo MSSV hoặc họ tên thí sinh..."
          />
        </div>
        <div class="d-flex flex-wrap gap-2">
          <span class="badge" style="background: #166534; color: #fff;">★ First to Solve (AC đầu tiên)</span>
          <span class="badge verdict-AC">+ / +k : Đã đạt AC</span>
          <span class="badge verdict-WA">-k : Chưa đạt AC (k lần thử)</span>
        </div>
      </div>
    </div>

    <div v-if="scoreboard" class="tw">
      <table class="table-oj">
        <thead>
          <tr>
            <th style="width: 90px;">Hạng</th>
            <th>Thí sinh</th>
            <th style="text-align: center; width: 100px;">Số bài AC</th>
            <th style="text-align: center; width: 120px;">Tổng Penalty</th>
            <th
              v-for="lbl in scoreboard.problemLabels"
              :key="lbl"
              style="text-align: center; min-width: 82px;"
            >
              Bài {{ lbl }}
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="filteredRows.length === 0">
            <td :colspan="4 + scoreboard.problemLabels.length" style="text-align: center; padding: 2.2rem; color: var(--text-muted);">
              Chưa có dữ liệu bảng xếp hạng phù hợp.
            </td>
          </tr>
          <tr
            v-for="row in filteredRows"
            :key="row.studentId"
            :class="{ 'icpc-row-me': row.studentId === currentUser?.userId }"
          >
            <td><strong>{{ rankMedal(row.rank) }}</strong></td>
            <td>
              <div style="font-weight: 700;">
                {{ row.studentName }}
                <span v-if="row.studentId === currentUser?.userId" class="badge badge-UPCOMING ms-1">Bạn</span>
              </div>
              <div style="font-size: 0.75rem; color: var(--text-muted);">
                MSSV: <code>{{ row.studentId }}</code> • Lớp {{ row.className }}
              </div>
            </td>
            <td style="text-align: center; font-size: 1.05rem; font-weight: 800; color: var(--success-strong);">
              {{ row.solvedCount }}
            </td>
            <td style="text-align: center; font-family: var(--font-mono); font-weight: 700;">
              {{ row.totalPenaltyMinutes }}p
            </td>
            <td
              v-for="cell in row.problemCells"
              :key="cell.problemId"
              :class="cellClass(cell)"
              style="text-align: center;"
            >
              <div>{{ cellText(cell) }}</div>
              <div v-if="cell.solved" style="font-size: 0.7rem; font-weight: 500; opacity: 0.88;">
                {{ cell.solvedMinute }}p
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </StudentLayout>
</template>
