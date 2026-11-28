<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';

const route = useRoute();
const contestId = computed(() => Number(route.params.contestId));

const activeTab = ref('scoreboard');
const scoreboard = ref(null);
const submissions = ref([]);
const selectedSubmission = ref(null);
const errorMsg = ref('');
let refreshTimer = null;

async function loadAll() {
  try {
    const [sbRes, subRes] = await Promise.all([
      api.get(`/contests/${contestId.value}/scoreboard`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    scoreboard.value = sbRes.data;
    submissions.value = subRes.data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

async function inspectSubmission(submissionId) {
  try {
    const { data } = await api.get(`/submissions/${submissionId}`);
    selectedSubmission.value = data;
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

function formatAcceptedBadge(cell) {
  if (!cell.solved) {
    return cell.attempts > 0 ? `-${cell.attempts}` : '·';
  }
  return cell.wrongAttemptsBeforeAc > 0 ? `+${cell.wrongAttemptsBeforeAc}` : '+';
}

onMounted(() => {
  loadAll();
  refreshTimer = setInterval(loadAll, 10000);
});

onBeforeUnmount(() => {
  if (refreshTimer) clearInterval(refreshTimer);
});
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>{{ scoreboard?.contestTitle || 'Giám Sát Contest ICPC' }}</h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Tự động cập nhật mỗi 10 giây • Quy tắc ICPC thuần: AC 100% test + phạt {{ scoreboard?.penaltyMinutesPerWrongAttempt || 20 }} phút/lần sai (không phạt lỗi biên dịch CE)
        </div>
      </div>
      <button class="btn btn-secondary" @click="loadAll">Làm mới ngay</button>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div style="display: flex; gap: 0.6rem; margin-bottom: 1rem;">
      <button
        class="btn"
        :class="activeTab === 'scoreboard' ? 'btn-primary' : 'btn-secondary'"
        @click="activeTab = 'scoreboard'"
      >
        Bảng Xếp Hạng ICPC ({{ scoreboard?.rows?.length || 0 }})
      </button>
      <button
        class="btn"
        :class="activeTab === 'submissions' ? 'btn-primary' : 'btn-secondary'"
        @click="activeTab = 'submissions'"
      >
        Toàn Bộ Bài Nộp ({{ submissions.length }})
      </button>
    </div>

    <div v-if="activeTab === 'scoreboard' && scoreboard" class="card">
      <div v-if="Object.keys(scoreboard.verdictDistribution || {}).length" style="margin-bottom: 1rem; display: flex; gap: 0.6rem; flex-wrap: wrap;">
        <span
          v-for="(cnt, verdictKey) in scoreboard.verdictDistribution"
          :key="verdictKey"
          class="badge"
          :class="`verdict-${verdictKey}`"
        >
          {{ verdictKey }}: {{ cnt }}
        </span>
      </div>

      <table class="table">
        <thead>
          <tr>
            <th style="width: 65px;">Hạng</th>
            <th>MSSV</th>
            <th>Họ và tên</th>
            <th style="text-align: center;">Solved</th>
            <th style="text-align: center;">Penalty</th>
            <th v-for="p in scoreboard.problems" :key="p.problemId" style="text-align: center;">
              <div><strong>{{ p.problemLabel }}</strong></div>
              <div style="font-size: 0.7rem; font-weight: 400;">{{ p.acceptedCount }}/{{ p.totalSubmissions }}</div>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in scoreboard.rows" :key="row.studentId">
            <td><strong>#{{ row.rank }}</strong></td>
            <td><code>{{ row.studentId }}</code></td>
            <td>{{ row.studentName }}</td>
            <td style="text-align: center;"><strong>{{ row.solvedCount }}</strong></td>
            <td style="text-align: center;">{{ row.totalPenaltyMinutes }}</td>
            <td v-for="cell in row.problemCells" :key="cell.problemId" :class="cellClass(cell)">
              <span>{{ formatAcceptedBadge(cell) }}</span>
              <span v-if="cell.solved" class="icpc-sub">{{ cell.solvedMinute }}p</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="activeTab === 'submissions'" class="card">
      <table class="table">
        <thead>
          <tr>
            <th>#ID</th>
            <th>Thời gian</th>
            <th>Sinh viên</th>
            <th>Bài</th>
            <th>Ngôn ngữ</th>
            <th>Verdict</th>
            <th>Test đạt</th>
            <th>Thời gian chạy</th>
            <th>Mã nguồn</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="s in submissions" :key="s.submissionId">
            <td>#{{ s.submissionId }}</td>
            <td>{{ s.submittedAt.replace('T', ' ') }}</td>
            <td>{{ s.studentName }} (<code>{{ s.studentId }}</code>)</td>
            <td><strong>{{ s.problemLabel }}</strong> — {{ s.problemCode }}</td>
            <td><code>{{ s.language }}</code></td>
            <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
            <td>{{ s.passedTestCount }} / {{ s.totalTestCount }}</td>
            <td>{{ s.executionTimeMs }} ms</td>
            <td>
              <button class="btn btn-secondary btn-sm" @click="inspectSubmission(s.submissionId)">
                Xem code C/C++
              </button>
            </td>
          </tr>
          <tr v-if="submissions.length === 0">
            <td colspan="9" style="text-align: center; color: var(--text-muted);">Chưa có bài nộp nào.</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="selectedSubmission" class="modal-backdrop" @click.self="selectedSubmission = null">
      <div class="modal-panel">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem;">
          <h3 style="margin: 0;">
            Bài nộp #{{ selectedSubmission.summary.submissionId }} —
            {{ selectedSubmission.summary.studentName }} ({{ selectedSubmission.summary.studentId }})
          </h3>
          <button class="btn btn-secondary btn-sm" @click="selectedSubmission = null">Đóng</button>
        </div>

        <div style="margin-bottom: 0.75rem; font-size: 0.9rem;">
          Bài <strong>{{ selectedSubmission.summary.problemLabel }} ({{ selectedSubmission.summary.problemCode }})</strong> •
          Ngôn ngữ: <code>{{ selectedSubmission.summary.language }}</code> •
          Kết quả: <span class="badge" :class="`verdict-${selectedSubmission.summary.verdict}`">{{ selectedSubmission.summary.verdict }}</span>
          ({{ selectedSubmission.summary.passedTestCount }}/{{ selectedSubmission.summary.totalTestCount }} test • {{ selectedSubmission.summary.executionTimeMs }} ms)
        </div>

        <div v-if="selectedSubmission.compileMessage">
          <strong>Thông báo trình biên dịch (gcc/g++):</strong>
          <pre class="code-block">{{ selectedSubmission.compileMessage }}</pre>
        </div>

        <strong>Mã nguồn sinh viên nộp:</strong>
        <pre class="code-block">{{ selectedSubmission.sourceCode }}</pre>

        <div v-if="selectedSubmission.testResults?.length" style="margin-top: 1rem;">
          <strong>Chi tiết từng bộ kiểm thử đã chạy:</strong>
          <table class="table" style="margin-top: 0.5rem;">
            <thead>
              <tr>
                <th>Test #</th>
                <th>Loại</th>
                <th>Verdict</th>
                <th>Thời gian</th>
                <th>Output thực tế</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="tr in selectedSubmission.testResults" :key="tr.orderIndex">
                <td>#{{ tr.orderIndex }}</td>
                <td>{{ tr.sample ? 'Sample' : 'Hidden' }}</td>
                <td><span class="badge" :class="`verdict-${tr.verdict}`">{{ tr.verdict }}</span></td>
                <td>{{ tr.executionTimeMs }} ms</td>
                <td><code>{{ tr.actualPreview || '—' }}</code></td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </LecturerLayout>
</template>
