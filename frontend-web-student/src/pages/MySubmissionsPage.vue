<script setup>
import { onMounted, ref } from 'vue';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';

const submissions = ref([]);
const selectedDetail = ref(null);
const errorMsg = ref('');

async function loadSubmissions() {
  try {
    const { data } = await api.get('/submissions/me');
    submissions.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

async function openDetail(id) {
  try {
    const { data } = await api.get(`/submissions/${id}`);
    selectedDetail.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

onMounted(loadSubmissions);
</script>

<template>
  <StudentLayout>
    <h1 style="margin-top: 0;">Lịch Sử Nộp Bài C/C++ Của Tôi</h1>
    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div class="card">
      <table class="table">
        <thead>
          <tr>
            <th>#ID</th>
            <th>Thời điểm nộp</th>
            <th>Bài toán</th>
            <th>Ngôn ngữ</th>
            <th>Verdict</th>
            <th>Test đạt</th>
            <th>Thời gian chạy</th>
            <th>Chi tiết</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="s in submissions" :key="s.submissionId">
            <td>#{{ s.submissionId }}</td>
            <td>{{ s.submittedAt.replace('T', ' ') }}</td>
            <td><strong>{{ s.problemLabel }}</strong> — {{ s.problemTitle }}</td>
            <td><code>{{ s.language }}</code></td>
            <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
            <td>{{ s.passedTestCount }} / {{ s.totalTestCount }}</td>
            <td>{{ s.executionTimeMs }} ms</td>
            <td>
              <button class="btn btn-secondary btn-sm" @click="openDetail(s.submissionId)">Xem code</button>
            </td>
          </tr>
          <tr v-if="submissions.length === 0">
            <td colspan="8" style="text-align: center; color: var(--text-muted);">Bạn chưa có bài nộp nào.</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="selectedDetail" class="modal-backdrop" @click.self="selectedDetail = null">
      <div class="modal-panel">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem;">
          <h3 style="margin: 0;">
            Bài nộp #{{ selectedDetail.summary.submissionId }} — {{ selectedDetail.summary.problemTitle }}
          </h3>
          <button class="btn btn-secondary btn-sm" @click="selectedDetail = null">Đóng</button>
        </div>

        <div style="margin-bottom: 0.75rem;">
          Kết quả:
          <span class="badge" :class="`verdict-${selectedDetail.summary.verdict}`">
            {{ selectedDetail.summary.verdict }} — {{ selectedDetail.summary.verdictDescription }}
          </span>
          ({{ selectedDetail.summary.passedTestCount }}/{{ selectedDetail.summary.totalTestCount }} test)
        </div>

        <div v-if="selectedDetail.compileMessage">
          <strong>Thông báo biên dịch (gcc/g++):</strong>
          <div class="sample-box">{{ selectedDetail.compileMessage }}</div>
        </div>

        <strong>Mã nguồn đã nộp:</strong>
        <div class="sample-box">{{ selectedDetail.sourceCode }}</div>
      </div>
    </div>
  </StudentLayout>
</template>
