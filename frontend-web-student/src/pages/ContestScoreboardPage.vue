<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage, getStoredUser } from '@/services/api';

const route = useRoute();
const contestId = computed(() => Number(route.params.contestId));
const currentUser = getStoredUser();

const scoreboard = ref(null);
const errorMsg = ref('');
let timer = null;

async function fetchScoreboard() {
  try {
    const { data } = await api.get(`/contests/${contestId.value}/scoreboard`);
    scoreboard.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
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
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; flex-wrap: wrap; gap: 0.75rem;">
      <div>
        <h1 style="margin: 0;">Bảng Xếp Hạng ICPC — {{ scoreboard?.contestTitle || '...' }}</h1>
        <div style="font-size: 0.88rem; color: var(--text-muted);">
          Xếp hạng theo số bài đạt AC giảm dần, sau đó theo tổng Penalty tăng dần (+{{ scoreboard?.penaltyMinutesPerWrongAttempt || 20 }} phút/lần sai trước AC)
        </div>
      </div>
      <div style="display: flex; gap: 0.5rem;">
        <router-link :to="`/contests/${contestId}/arena`" class="btn btn-primary">Quay lại Phòng Thi</router-link>
        <button class="btn btn-secondary" @click="fetchScoreboard">Làm mới</button>
      </div>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div v-if="scoreboard" class="card" style="overflow-x: auto;">
      <table class="table">
        <thead>
          <tr>
            <th>Hạng</th>
            <th>MSSV</th>
            <th>Sinh viên</th>
            <th style="text-align: center;">Solved</th>
            <th style="text-align: center;">Penalty</th>
            <th v-for="p in scoreboard.problems" :key="p.problemId" style="text-align: center;">
              <strong>{{ p.problemLabel }}</strong>
              <div style="font-size: 0.7rem; font-weight: 400;">{{ p.acceptedCount }}/{{ p.totalSubmissions }}</div>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="row in scoreboard.rows"
            :key="row.studentId"
            :style="row.studentId === currentUser?.userId ? 'background: #eff6ff;' : ''"
          >
            <td><strong>#{{ row.rank }}</strong></td>
            <td><code>{{ row.studentId }}</code></td>
            <td>
              {{ row.studentName }}
              <span v-if="row.studentId === currentUser?.userId" class="badge badge-EASY" style="margin-left: 4px;">Bạn</span>
            </td>
            <td style="text-align: center;"><strong>{{ row.solvedCount }}</strong></td>
            <td style="text-align: center;">{{ row.totalPenaltyMinutes }}</td>
            <td v-for="cell in row.problemCells" :key="cell.problemId" :class="cellClass(cell)">
              <span>{{ cellText(cell) }}</span>
              <span v-if="cell.solved" class="icpc-sub">{{ cell.solvedMinute }}p</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </StudentLayout>
</template>
