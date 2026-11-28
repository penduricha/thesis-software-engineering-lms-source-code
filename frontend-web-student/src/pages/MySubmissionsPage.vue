<script setup>
import { computed, onMounted, ref } from 'vue';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import { EditorState } from '@codemirror/state';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { useToast } from '@/composables/useToast';

const toast = useToast();
const readOnlyExtensions = [cpp(), oneDark, EditorState.readOnly.of(true)];

const submissions = ref([]);
const selectedDetail = ref(null);
const copied = ref(false);

const filterVerdict = ref('');
const searchProblem = ref('');

const filteredSubmissions = computed(() => {
  const q = searchProblem.value.trim().toLowerCase();
  return submissions.value.filter((s) => {
    const matchVerdict = !filterVerdict.value || s.verdict === filterVerdict.value;
    const matchText =
      !q ||
      s.problemCode.toLowerCase().includes(q) ||
      s.problemTitle.toLowerCase().includes(q);
    return matchVerdict && matchText;
  });
});

async function loadSubmissions() {
  try {
    const { data } = await api.get('/submissions/me');
    submissions.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function openDetail(id) {
  copied.value = false;
  try {
    const { data } = await api.get(`/submissions/${id}`);
    selectedDetail.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function copyCode() {
  if (!selectedDetail.value?.sourceCode) return;
  try {
    await navigator.clipboard.writeText(selectedDetail.value.sourceCode);
    copied.value = true;
    toast.success('Đã sao chép mã nguồn bài nộp.');
    setTimeout(() => {
      copied.value = false;
    }, 2000);
  } catch {
    toast.error('Không thể tự động sao chép.');
  }
}

onMounted(loadSubmissions);
</script>

<template>
  <StudentLayout>
    <div class="page-head">
      <div>
        <h1 class="page-title">Nhật Ký Bài Nộp C/C++ Cá Nhân</h1>
        <p class="page-sub">
          Tra cứu toàn bộ mã nguồn C11 / C++17, kết quả chấm từng Test Case và thông báo trình biên dịch
        </p>
      </div>
      <button class="btn btn-secondary" @click="loadSubmissions">↻ Làm mới</button>
    </div>

    <div class="card" style="padding: 0.9rem 1.15rem;">
      <div class="row g-2 align-items-center">
        <div class="col-12 col-md-7">
          <input
            v-model="searchProblem"
            class="input"
            placeholder="Tìm theo mã bài toán hoặc tiêu đề bài toán..."
          />
        </div>
        <div class="col-12 col-md-5">
          <select v-model="filterVerdict" class="select">
            <option value="">Tất cả kết quả Verdict ({{ submissions.length }})</option>
            <option value="AC">AC — Accepted (Đạt 100% test)</option>
            <option value="WA">WA — Wrong Answer (Sai kết quả)</option>
            <option value="TLE">TLE — Time Limit Exceeded</option>
            <option value="MLE">MLE — Memory Limit Exceeded</option>
            <option value="RE">RE — Runtime Error</option>
            <option value="CE">CE — Compile Error</option>
          </select>
        </div>
      </div>
    </div>

    <div v-if="filteredSubmissions.length === 0" class="empty-box">
      <strong>Chưa có bài nộp nào phù hợp</strong>
      <span>Khi bạn nộp bài trong phòng thi ICPC, toàn bộ lịch sử mã nguồn sẽ được lưu tại đây.</span>
    </div>

    <div v-else class="tw">
      <table class="table-oj">
        <thead>
          <tr>
            <th>#ID</th>
            <th>Thời điểm nộp</th>
            <th>Bài toán</th>
            <th>Ngôn ngữ</th>
            <th>Verdict</th>
            <th>Bộ test đạt</th>
            <th>Runtime / RAM</th>
            <th style="text-align: right;">Chi tiết</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="s in filteredSubmissions" :key="s.submissionId">
            <td><code>#{{ s.submissionId }}</code></td>
            <td style="font-size: 0.82rem;">{{ s.submittedAt.replace('T', ' ').slice(0, 19) }}</td>
            <td>
              <div style="font-weight: 700;">Bài {{ s.problemLabel }} — {{ s.problemTitle }}</div>
              <span class="b b-code" style="font-size: 0.7rem; padding: 0.08rem 0.45rem;">{{ s.problemCode }}</span>
            </td>
            <td><code>{{ s.language === 'CPP' ? 'C++17' : 'C11' }}</code></td>
            <td>
              <span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span>
            </td>
            <td><strong>{{ s.passedTestCount }}</strong> / {{ s.totalTestCount }}</td>
            <td style="font-size: 0.82rem; font-family: var(--font-mono);">
              {{ s.executionTimeMs }} ms • {{ s.memoryKb }} KB
            </td>
            <td style="text-align: right;">
              <button class="btn btn-secondary btn-sm" @click="openDetail(s.submissionId)">
                Xem mã nguồn
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Modal Xem Chi Tiết Mã Nguồn & Bộ Test -->
    <div v-if="selectedDetail" class="modal-backdrop-oj" @click.self="selectedDetail = null">
      <div class="modal-panel" style="max-width: 820px;">
        <div class="d-flex justify-content-between align-items-start gap-2 mb-3 pb-2" style="border-bottom: 1px solid var(--border);">
          <div>
            <h3 style="margin: 0 0 0.25rem; font-size: 1.18rem; font-weight: 700;">
              Bài nộp #{{ selectedDetail.summary.submissionId }} — Bài {{ selectedDetail.summary.problemLabel }}: {{ selectedDetail.summary.problemTitle }}
            </h3>
            <div class="d-flex flex-wrap align-items-center gap-2">
              <span class="badge" :class="`verdict-${selectedDetail.summary.verdict}`">
                {{ selectedDetail.summary.verdict }}
              </span>
              <span class="badge badge-ENDED">
                Đạt {{ selectedDetail.summary.passedTestCount }} / {{ selectedDetail.summary.totalTestCount }} test
              </span>
              <span class="badge badge-ENDED">
                ⏱ {{ selectedDetail.summary.executionTimeMs }} ms
              </span>
              <span class="badge badge-ENDED">
                💾 {{ selectedDetail.summary.memoryKb }} KB
              </span>
            </div>
          </div>

          <div class="d-flex gap-2">
            <button class="btn btn-secondary btn-sm" @click="copyCode">
              {{ copied ? '✓ Đã chép' : 'Sao chép Code' }}
            </button>
            <button class="btn btn-secondary btn-sm" @click="selectedDetail = null">Đóng</button>
          </div>
        </div>

        <div v-if="selectedDetail.compileMessage" class="mb-3">
          <div style="font-size: 0.8rem; font-weight: 700; color: var(--danger-strong); margin-bottom: 0.3rem;">
            Thông báo trình biên dịch:
          </div>
          <div class="lc-io-block" style="background: var(--danger-soft); color: var(--danger-strong);">
            {{ selectedDetail.compileMessage }}
          </div>
        </div>

        <div style="border-radius: 8px; overflow: hidden; border: 1px solid var(--border); margin-bottom: 1rem;">
          <Codemirror
            :model-value="selectedDetail.sourceCode"
            :style="{ maxHeight: '360px' }"
            :extensions="readOnlyExtensions"
          />
        </div>

        <div v-if="selectedDetail.testResults?.length">
          <div style="font-size: 0.84rem; font-weight: 700; margin-bottom: 0.45rem;">
            Chi tiết từng Test Case:
          </div>
          <div class="d-flex flex-wrap gap-2">
            <div
              v-for="tr in selectedDetail.testResults"
              :key="tr.orderIndex"
              class="d-inline-flex align-items-center gap-1 px-2 py-1"
              style="border-radius: 7px; border: 1px solid var(--border); background: var(--tile); font-size: 0.78rem;"
            >
              <strong>Test #{{ tr.orderIndex }}</strong>
              <span style="color: var(--text-muted);">{{ tr.sample ? '(Mẫu)' : '(Ẩn)' }}</span>
              <span class="badge" :class="`verdict-${tr.verdict}`">{{ tr.verdict }}</span>
              <span style="color: var(--text-muted);">{{ tr.executionTimeMs }}ms</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </StudentLayout>
</template>
