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
    setTimeout(() => { copied.value = false; }, 2000);
  } catch {
    toast.error('Không thể tự động sao chép.');
  }
}

onMounted(loadSubmissions);
</script>

<template>
  <StudentLayout>
    <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.15rem; flex-wrap: wrap;">
      <div>
        <h1 style="margin: 0 0 0.2rem; font-size: 1.45rem; letter-spacing: -0.02em;">
          Nhật Ký Bài Nộp C/C++ Cá Nhân
        </h1>
        <div style="color: var(--text-muted); font-size: 0.88rem;">
          Tra cứu lại toàn bộ mã nguồn C11 / C++17 và thông báo biên dịch qua các kỳ thi
        </div>
      </div>

      <div style="display: flex; gap: 0.6rem; flex-wrap: wrap;">
        <input v-model="searchProblem" class="input" style="width: 240px;" placeholder="Tìm theo mã / tên bài toán..." />
        <select v-model="filterVerdict" class="select" style="width: 190px;">
          <option value="">Mọi kết quả Verdict</option>
          <option value="AC">AC — Accepted</option>
          <option value="WA">WA — Wrong Answer</option>
          <option value="TLE">TLE — Time Limit</option>
          <option value="RE">RE — Runtime Error</option>
          <option value="CE">CE — Compile Error</option>
        </select>
      </div>
    </div>

    <div class="card" style="padding: 0;">
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>#ID</th>
              <th>Thời điểm nộp</th>
              <th>Bài toán</th>
              <th>Ngôn ngữ</th>
              <th>Verdict</th>
              <th>Bộ test vượt qua</th>
              <th>Thời gian chạy</th>
              <th style="text-align: right;">Mã nguồn</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in filteredSubmissions" :key="s.submissionId">
              <td><code>#{{ s.submissionId }}</code></td>
              <td style="font-size: 0.82rem;">{{ s.submittedAt.replace('T', ' ').slice(0, 19) }}</td>
              <td>
                <strong>Bài {{ s.problemLabel }}</strong> — {{ s.problemTitle }}
                <div style="font-size: 0.74rem; color: var(--text-muted);"><code>{{ s.problemCode }}</code></div>
              </td>
              <td><code>{{ s.language }}</code></td>
              <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
              <td><strong>{{ s.passedTestCount }}</strong> / {{ s.totalTestCount }}</td>
              <td>{{ s.executionTimeMs }} ms</td>
              <td style="text-align: right;">
                <button class="btn btn-secondary btn-sm" @click="openDetail(s.submissionId)">
                  Xem lại code
                </button>
              </td>
            </tr>
            <tr v-if="filteredSubmissions.length === 0">
              <td colspan="8" class="empty-state">
                Không có lượt nộp bài nào phù hợp.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-if="selectedDetail" class="modal-backdrop" @click.self="selectedDetail = null">
      <div class="modal-panel">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 0.85rem;">
          <div>
            <h3 style="margin: 0 0 0.25rem;">
              Bài nộp #{{ selectedDetail.summary.submissionId }} — {{ selectedDetail.summary.problemTitle }}
            </h3>
            <div style="font-size: 0.85rem; display: flex; gap: 0.55rem; align-items: center; flex-wrap: wrap;">
              <span class="badge" :class="`verdict-${selectedDetail.summary.verdict}`">
                {{ selectedDetail.summary.verdict }} — {{ selectedDetail.summary.verdictDescription }}
              </span>
              <span>• Vượt qua {{ selectedDetail.summary.passedTestCount }}/{{ selectedDetail.summary.totalTestCount }} test</span>
              <span>• {{ selectedDetail.summary.executionTimeMs }} ms</span>
            </div>
          </div>
          <div style="display: flex; gap: 0.45rem;">
            <button class="btn btn-secondary btn-sm" @click="copyCode">
              {{ copied ? '✓ Đã sao chép' : 'Sao chép code' }}
            </button>
            <button class="btn btn-secondary btn-sm" @click="selectedDetail = null">Đóng</button>
          </div>
        </div>

        <div v-if="selectedDetail.compileMessage" style="margin-bottom: 0.9rem;">
          <strong style="font-size: 0.83rem; color: var(--danger);">Thông báo trình biên dịch (gcc/g++):</strong>
          <div class="sample-box">{{ selectedDetail.compileMessage }}</div>
        </div>

        <Codemirror
          :model-value="selectedDetail.sourceCode"
          :style="{ height: '340px', borderRadius: '10px', overflow: 'hidden' }"
          :extensions="readOnlyExtensions"
        />
      </div>
    </div>
  </StudentLayout>
</template>
