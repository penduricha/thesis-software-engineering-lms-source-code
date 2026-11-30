<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import { EditorState } from '@codemirror/state';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { useToast } from '@/composables/useToast';

const route = useRoute();
const toast = useToast();
const contestId = computed(() => Number(route.params.contestId));

const readOnlyExtensions = [cpp(), oneDark, EditorState.readOnly.of(true)];

const activeTab = ref('scoreboard');
const scoreboard = ref(null);
const submissions = ref([]);
const selectedSubmission = ref(null);
const copiedSource = ref(false);

const filterVerdict = ref('');
const filterProblem = ref('');
const filterStudent = ref('');

let refreshTimer = null;

const acRatePercent = computed(() => {
  if (!submissions.value.length) return 0;
  const acCount = submissions.value.filter((s) => s.verdict === 'AC').length;
  return Math.round((acCount * 100) / submissions.value.length);
});

const filteredSubmissions = computed(() => {
  const q = filterStudent.value.trim().toLowerCase();
  return submissions.value.filter((s) => {
    const matchVerdict = !filterVerdict.value || s.verdict === filterVerdict.value;
    const matchProb = !filterProblem.value || s.problemLabel === filterProblem.value;
    const matchText =
      !q ||
      s.studentId.toLowerCase().includes(q) ||
      s.studentName.toLowerCase().includes(q) ||
      s.problemCode.toLowerCase().includes(q);
    return matchVerdict && matchProb && matchText;
  });
});

async function loadAll() {
  try {
    const [sbRes, subRes] = await Promise.all([
      api.get(`/contests/${contestId.value}/scoreboard`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    scoreboard.value = sbRes.data;
    submissions.value = subRes.data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function inspectSubmission(submissionId) {
  copiedSource.value = false;
  try {
    const { data } = await api.get(`/submissions/${submissionId}`);
    selectedSubmission.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function copyStudentSource() {
  if (!selectedSubmission.value?.sourceCode) return;
  try {
    await navigator.clipboard.writeText(selectedSubmission.value.sourceCode);
    copiedSource.value = true;
    toast.success('Đã chép mã nguồn vào bộ nhớ tạm.');
    setTimeout(() => { copiedSource.value = false; }, 2000);
  } catch {
    toast.error('Trình duyệt không cho phép sao chép tự động.');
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
    <div class="breadcrumb">
      <router-link to="/courses">Lớp học phần</router-link>
      <span>/</span>
      <span>Trung tâm Giám sát Contest ICPC</span>
    </div>

    <div class="page-header">
      <div>
        <h1>{{ scoreboard?.contestTitle || 'Đang tải dữ liệu Contest...' }}</h1>
        <div class="page-subtitle">
          ● Đồng bộ trực tiếp mỗi 10 giây • Quy tắc Pure ICPC: Solved khi đạt <code>AC</code> 100% test • Phạt +{{ scoreboard?.penaltyMinutesPerWrongAttempt || 20 }} phút/lần sai (miễn phạt lỗi <code>CE</code>)
        </div>
      </div>
      <button class="btn btn-secondary" @click="loadAll">↻ Làm mới ngay</button>
    </div>

    <!-- KPI Giám sát trực tiếp -->
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Thí sinh trên bảng điểm</div>
        <div class="kpi-value">{{ scoreboard?.rows?.length || 0 }}</div>
        <div class="kpi-meta">Xếp hạng tự động theo chuẩn ICPC</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Tổng số bài đã nộp</div>
        <div class="kpi-value">{{ submissions.length }}</div>
        <div class="kpi-meta">Tất cả ngôn ngữ C11 & C++17</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Tỷ lệ lời giải Accepted</div>
        <div class="kpi-value" style="color: var(--success);">{{ acRatePercent }}%</div>
        <div class="kpi-meta">Vượt qua 100% Sample & Hidden tests</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Số bài trong đề thi</div>
        <div class="kpi-value">{{ scoreboard?.problems?.length || 0 }}</div>
        <div class="kpi-meta">Đánh nhãn chuẩn A, B, C...</div>
      </div>
    </div>

    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; flex-wrap: wrap; gap: 0.75rem;">
      <div class="segmented-tabs">
        <button class="seg-btn" :class="{ active: activeTab === 'scoreboard' }" @click="activeTab = 'scoreboard'">
          Bảng Xếp Hạng ICPC ({{ scoreboard?.rows?.length || 0 }})
        </button>
        <button class="seg-btn" :class="{ active: activeTab === 'submissions' }" @click="activeTab = 'submissions'">
          Nhật Ký Bài Nộp & Soi Code ({{ submissions.length }})
        </button>
      </div>

      <!-- Chú giải màu sắc chuẩn ICPC -->
      <div v-if="activeTab === 'scoreboard'" style="display: flex; gap: 0.55rem; align-items: center; font-size: 0.78rem; flex-wrap: wrap;">
        <span class="badge" style="background: #15803d; color: #fff;">★ Giải đúng đầu tiên (First to Solve)</span>
        <span class="badge verdict-AC">+k : Đã AC (k lần sai trước đó)</span>
        <span class="badge verdict-WA">-k : Chưa AC (k lần nộp sai)</span>
      </div>
    </div>

    <!-- Bảng xếp hạng ICPC -->
    <div v-if="activeTab === 'scoreboard' && scoreboard" class="card" style="padding: 0;">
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
                <div style="font-size: 0.69rem; font-weight: 500; text-transform: none;">{{ p.acceptedCount }}/{{ p.totalSubmissions }} AC</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in scoreboard.rows" :key="row.studentId">
              <td style="text-align: center;">
                <strong :style="row.rank <= 3 && row.solvedCount > 0 ? 'color: var(--primary); font-size: 0.98rem;' : ''">
                  #{{ row.rank }}
                </strong>
              </td>
              <td><code>{{ row.studentId }}</code></td>
              <td><strong>{{ row.studentName }}</strong></td>
              <td style="text-align: center; font-size: 1rem;"><strong>{{ row.solvedCount }}</strong></td>
              <td style="text-align: center; font-family: var(--font-mono);">{{ row.totalPenaltyMinutes }}</td>
              <td v-for="cell in row.problemCells" :key="cell.problemId" :class="cellClass(cell)">
                <span>{{ cell.firstToSolve ? '★ ' : '' }}{{ formatAcceptedBadge(cell) }}</span>
                <span v-if="cell.solved" class="icpc-sub">{{ cell.solvedMinute }} phút</span>
              </td>
            </tr>
            <tr v-if="scoreboard.rows.length === 0">
              <td :colspan="5 + scoreboard.problems.length" class="empty-state">
                <h3>Chưa có thí sinh nào tham gia hoặc nộp bài</h3>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Nhật ký bài nộp kèm bộ lọc đa tiêu chí -->
    <div v-if="activeTab === 'submissions'">
      <div class="card" style="padding: 0.95rem 1.2rem;">
        <div class="grid-3">
          <div>
            <input v-model="filterStudent" class="input" placeholder="Tìm theo MSSV, họ tên hoặc mã bài..." />
          </div>
          <div>
            <select v-model="filterProblem" class="select">
              <option value="">Tất cả các bài (A, B, C...)</option>
              <option v-for="p in scoreboard?.problems || []" :key="p.problemId" :value="p.problemLabel">
                Bài {{ p.problemLabel }} — {{ p.title }}
              </option>
            </select>
          </div>
          <div>
            <select v-model="filterVerdict" class="select">
              <option value="">Tất cả trạng thái Verdict</option>
              <option value="AC">AC — Accepted</option>
              <option value="WA">WA — Wrong Answer</option>
              <option value="TLE">TLE — Time Limit Exceeded</option>
              <option value="MLE">MLE — Memory Limit Exceeded</option>
              <option value="RE">RE — Runtime Error</option>
              <option value="CE">CE — Compilation Error</option>
            </select>
          </div>
        </div>
      </div>

      <div class="card" style="padding: 0;">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>#ID</th>
                <th>Thời điểm nộp</th>
                <th>Sinh viên</th>
                <th>Bài toán</th>
                <th>Ngôn ngữ</th>
                <th>Verdict</th>
                <th>Bộ test đạt</th>
                <th>Thời gian chạy</th>
                <th style="text-align: right;">Kiểm tra mã nguồn</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="s in filteredSubmissions" :key="s.submissionId">
                <td><code>#{{ s.submissionId }}</code></td>
                <td style="font-size: 0.82rem;">{{ s.submittedAt.replace('T', ' ').slice(0, 19) }}</td>
                <td>
                  <strong>{{ s.studentName }}</strong>
                  <div style="font-size: 0.75rem; color: var(--text-muted);"><code>{{ s.studentId }}</code></div>
                </td>
                <td><strong>Bài {{ s.problemLabel }}</strong> ({{ s.problemCode }})</td>
                <td><code>{{ s.language }}</code></td>
                <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
                <td><strong>{{ s.passedTestCount }}</strong> / {{ s.totalTestCount }}</td>
                <td>{{ s.executionTimeMs }} ms</td>
                <td style="text-align: right;">
                  <button class="btn btn-primary btn-sm" @click="inspectSubmission(s.submissionId)">
                    Soi code C/C++
                  </button>
                </td>
              </tr>
              <tr v-if="filteredSubmissions.length === 0">
                <td colspan="9" class="empty-state">
                  <h3>Không có bài nộp nào khớp điều kiện lọc</h3>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- Modal Soi Mã Nguồn C/C++ với Syntax Highlighting & Chi tiết từng Test -->
    <div v-if="selectedSubmission" class="modal-backdrop" @click.self="selectedSubmission = null">
      <div class="modal-panel" style="max-width: 960px;">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 0.9rem;">
          <div>
            <h3 style="margin: 0 0 0.25rem;">
              Bài nộp #{{ selectedSubmission.summary.submissionId }} — {{ selectedSubmission.summary.studentName }} (<code>{{ selectedSubmission.summary.studentId }}</code>)
            </h3>
            <div style="font-size: 0.85rem; color: var(--text-secondary); display: flex; gap: 0.65rem; align-items: center; flex-wrap: wrap;">
              <span>Bài <strong>{{ selectedSubmission.summary.problemLabel }} ({{ selectedSubmission.summary.problemCode }})</strong></span>
              <span>•</span>
              <span>Ngôn ngữ: <code>{{ selectedSubmission.summary.language }}</code></span>
              <span>•</span>
              <span class="badge" :class="`verdict-${selectedSubmission.summary.verdict}`">{{ selectedSubmission.summary.verdict }}</span>
              <span>({{ selectedSubmission.summary.passedTestCount }}/{{ selectedSubmission.summary.totalTestCount }} test • {{ selectedSubmission.summary.executionTimeMs }} ms)</span>
            </div>
          </div>
          <div style="display: flex; gap: 0.45rem;">
            <button class="btn btn-secondary btn-sm" @click="copyStudentSource">
              {{ copiedSource ? '✓ Đã sao chép' : 'Sao chép code' }}
            </button>
            <button class="btn btn-secondary btn-sm" @click="selectedSubmission = null">Đóng</button>
          </div>
        </div>

        <div v-if="selectedSubmission.compileMessage" style="margin-bottom: 1rem;">
          <strong style="font-size: 0.84rem; color: var(--danger);">Thông báo lỗi biên dịch (gcc/g++):</strong>
          <pre class="code-block">{{ selectedSubmission.compileMessage }}</pre>
        </div>

        <div style="margin-bottom: 1.1rem;">
          <Codemirror
            :model-value="selectedSubmission.sourceCode"
            :style="{ height: '300px', borderRadius: '10px', overflow: 'hidden' }"
            :extensions="readOnlyExtensions"
          />
        </div>

        <div v-if="selectedSubmission.testResults?.length">
          <strong style="font-size: 0.9rem;">Chi tiết thực thi trên từng bộ kiểm thử:</strong>
          <div class="table-wrap" style="margin-top: 0.5rem;">
            <table class="table">
              <thead>
                <tr>
                  <th>Test #</th>
                  <th>Phân loại</th>
                  <th>Verdict</th>
                  <th>Thời gian</th>
                  <th>Output ghi nhận (Preview)</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="tr in selectedSubmission.testResults" :key="tr.orderIndex">
                  <td><strong>#{{ tr.orderIndex }}</strong></td>
                  <td>
                    <span class="badge" :class="tr.sample ? 'subj-INTRO_PROG' : 'badge-ENDED'">
                      {{ tr.sample ? 'Sample' : 'Hidden' }}
                    </span>
                  </td>
                  <td><span class="badge" :class="`verdict-${tr.verdict}`">{{ tr.verdict }}</span></td>
                  <td>{{ tr.executionTimeMs }} ms</td>
                  <td><code>{{ tr.actualPreview || '—' }}</code></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  </LecturerLayout>
</template>
