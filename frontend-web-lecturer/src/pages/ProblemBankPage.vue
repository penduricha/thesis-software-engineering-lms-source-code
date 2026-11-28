<script setup>
import { onMounted, ref } from 'vue';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { DIFFICULTIES, SUBJECT_AREAS } from '@/constants/ojConstants';

const problems = ref([]);
const subjectArea = ref('');
const difficulty = ref('');
const keyword = ref('');
const loading = ref(false);
const errorMsg = ref('');

async function fetchProblems() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const params = {};
    if (subjectArea.value) params.subjectArea = subjectArea.value;
    if (difficulty.value) params.difficulty = difficulty.value;
    if (keyword.value.trim()) params.keyword = keyword.value.trim();
    const { data } = await api.get('/problems', { params });
    problems.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    loading.value = false;
  }
}

async function removeProblem(problem) {
  if (!window.confirm(`Xác nhận xóa bài tập [${problem.problemCode}] "${problem.title}"?`)) {
    return;
  }
  try {
    await api.delete(`/problems/${problem.problemId}`);
    await fetchProblems();
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

onMounted(fetchProblems);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>Ngân Hàng Bài Tập C/C++ (Chuẩn ICPC)</h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Quản lý đề bài, giới hạn Time/Memory và bộ kiểm thử Sample & Hidden Test Cases
        </div>
      </div>
      <router-link to="/problems/new" class="btn btn-primary">+ Tạo Bài Tập C/C++ Mới</router-link>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div class="card">
      <div class="grid-3">
        <div class="form-group" style="margin-bottom: 0;">
          <label>Lọc theo học phần</label>
          <select v-model="subjectArea" class="select" @change="fetchProblems">
            <option value="">Tất cả học phần</option>
            <option v-for="s in SUBJECT_AREAS" :key="s.value" :value="s.value">{{ s.label }}</option>
          </select>
        </div>
        <div class="form-group" style="margin-bottom: 0;">
          <label>Độ khó</label>
          <select v-model="difficulty" class="select" @change="fetchProblems">
            <option value="">Mọi độ khó</option>
            <option v-for="d in DIFFICULTIES" :key="d.value" :value="d.value">{{ d.label }}</option>
          </select>
        </div>
        <div class="form-group" style="margin-bottom: 0;">
          <label>Tìm kiếm theo mã / tên bài</label>
          <div style="display: flex; gap: 0.4rem;">
            <input v-model="keyword" class="input" placeholder="VD: NMLT001, Dijkstra..." @keyup.enter="fetchProblems" />
            <button class="btn btn-secondary" @click="fetchProblems">Tìm</button>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div v-if="loading">Đang tải ngân hàng bài tập...</div>
      <table v-else class="table">
        <thead>
          <tr>
            <th>Mã bài</th>
            <th>Tiêu đề</th>
            <th>Môn học</th>
            <th>Độ khó</th>
            <th>Giới hạn</th>
            <th>Bộ kiểm thử</th>
            <th>Thao tác</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in problems" :key="p.problemId">
            <td><strong><code>{{ p.problemCode }}</code></strong></td>
            <td>{{ p.title }}</td>
            <td>{{ p.subjectDisplayName }}</td>
            <td><span class="badge" :class="`badge-${p.difficulty}`">{{ p.difficulty }}</span></td>
            <td>{{ p.timeLimitMs }} ms / {{ p.memoryLimitMb }} MB</td>
            <td>
              <strong>{{ p.totalTestCases }}</strong> test
              <span style="color: var(--text-muted); font-size: 0.8rem;">({{ p.sampleTestCases }} sample)</span>
            </td>
            <td style="display: flex; gap: 0.45rem;">
              <router-link :to="`/problems/${p.problemId}/edit`" class="btn btn-secondary btn-sm">Chỉnh sửa</router-link>
              <button class="btn btn-danger btn-sm" @click="removeProblem(p)">Xóa</button>
            </td>
          </tr>
          <tr v-if="problems.length === 0">
            <td colspan="7" style="text-align: center; color: var(--text-muted);">Không tìm thấy bài tập phù hợp.</td>
          </tr>
        </tbody>
      </table>
    </div>
  </LecturerLayout>
</template>
