<script setup>
import { computed, onMounted, ref } from 'vue';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { DIFFICULTIES, SUBJECT_AREAS } from '@/constants/ojConstants';
import { useToast } from '@/composables/useToast';

const toast = useToast();
const problems = ref([]);
const subjectArea = ref('');
const difficulty = ref('');
const keyword = ref('');
const loading = ref(false);
const previewProblem = ref(null);

const countByDifficulty = computed(() => {
  const counts = { EASY: 0, MEDIUM: 0, HARD: 0 };
  for (const p of problems.value) {
    if (counts[p.difficulty] !== undefined) counts[p.difficulty]++;
  }
  return counts;
});

async function fetchProblems() {
  loading.value = true;
  try {
    const params = {};
    if (subjectArea.value) params.subjectArea = subjectArea.value;
    if (difficulty.value) params.difficulty = difficulty.value;
    if (keyword.value.trim()) params.keyword = keyword.value.trim();
    const { data } = await api.get('/problems', { params });
    problems.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    loading.value = false;
  }
}

async function openPreview(problemId) {
  try {
    const { data } = await api.get(`/problems/${problemId}`);
    previewProblem.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function removeProblem(problem) {
  const ok = await toast.confirmAction({
    title: `Xóa bài tập ${problem.problemCode}?`,
    message: `Bạn sắp xóa bài "${problem.title}" khỏi Ngân hàng bài tập. Các bộ test đính kèm sẽ bị xóa vĩnh viễn.`,
    confirmText: 'Xóa bài tập',
    danger: true
  });
  if (!ok) return;

  try {
    await api.delete(`/problems/${problem.problemId}`);
    toast.success(`Đã xóa bài tập [${problem.problemCode}].`);
    await fetchProblems();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function resetFilters() {
  subjectArea.value = '';
  difficulty.value = '';
  keyword.value = '';
  fetchProblems();
}

onMounted(fetchProblems);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>Ngân Hàng Bài Tập C/C++ (Chuẩn ICPC)</h1>
        <div class="page-subtitle">
          Quản lý kho đề bài, cấu hình Time/Memory Limit và bộ kiểm thử Sample & Hidden Test Cases
        </div>
      </div>
      <router-link to="/problems/new" class="btn btn-primary">+ Soạn Bài Tập C/C++ Mới</router-link>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Tổng bài tập hiển thị</div>
        <div class="kpi-value">{{ problems.length }}</div>
        <div class="kpi-meta">Chuẩn đọc ghi <code>stdin/stdout</code></div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Mức Cơ bản (Easy)</div>
        <div class="kpi-value" style="color: #15803d;">{{ countByDifficulty.EASY }}</div>
        <div class="kpi-meta">Khởi động & Nhập môn</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Mức Trung bình (Medium)</div>
        <div class="kpi-value" style="color: #b45309;">{{ countByDifficulty.MEDIUM }}</div>
        <div class="kpi-meta">Kỹ thuật lập trình & Đồ thị</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Mức Nâng cao (Hard)</div>
        <div class="kpi-value" style="color: #b91c1c;">{{ countByDifficulty.HARD }}</div>
        <div class="kpi-meta">Tối ưu độ phức tạp thuật toán</div>
      </div>
    </div>

    <div class="card" style="padding: 1rem 1.25rem;">
      <div class="grid-3">
        <div class="form-group" style="margin-bottom: 0;">
          <label>Nhóm học phần</label>
          <select v-model="subjectArea" class="select" @change="fetchProblems">
            <option value="">Tất cả 4 nhóm môn học</option>
            <option v-for="s in SUBJECT_AREAS" :key="s.value" :value="s.value">{{ s.label }}</option>
          </select>
        </div>
        <div class="form-group" style="margin-bottom: 0;">
          <label>Mức độ khó</label>
          <select v-model="difficulty" class="select" @change="fetchProblems">
            <option value="">Tất cả độ khó</option>
            <option v-for="d in DIFFICULTIES" :key="d.value" :value="d.value">{{ d.label }}</option>
          </select>
        </div>
        <div class="form-group" style="margin-bottom: 0;">
          <label>Từ khóa (Mã bài / Tên bài)</label>
          <div style="display: flex; gap: 0.45rem;">
            <input v-model="keyword" class="input" placeholder="VD: NMLT001, Dijkstra, LIS..." @keyup.enter="fetchProblems" />
            <button class="btn btn-primary" @click="fetchProblems">Lọc</button>
            <button v-if="subjectArea || difficulty || keyword" class="btn btn-secondary" @click="resetFilters">Xóa lọc</button>
          </div>
        </div>
      </div>
    </div>

    <div class="card" style="padding: 0;">
      <div v-if="loading" style="padding: 1.5rem;">Đang tải ngân hàng bài tập...</div>
      <div v-else class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>Mã bài</th>
              <th>Tiêu đề bài toán</th>
              <th>Nhóm môn</th>
              <th>Độ khó</th>
              <th>Giới hạn tài nguyên</th>
              <th>Cấu trúc bộ test</th>
              <th style="text-align: right;">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in problems" :key="p.problemId">
              <td><code><strong>{{ p.problemCode }}</strong></code></td>
              <td>
                <div style="font-weight: 600;">{{ p.title }}</div>
              </td>
              <td><span class="badge" :class="`subj-${p.subjectArea}`">{{ p.subjectDisplayName }}</span></td>
              <td><span class="badge" :class="`badge-${p.difficulty}`">{{ p.difficulty }}</span></td>
              <td style="font-size: 0.83rem; color: var(--text-secondary);">
                ⏱ {{ p.timeLimitMs }} ms • 💾 {{ p.memoryLimitMb }} MB
              </td>
              <td>
                <span class="badge badge-ENDED">
                  {{ p.sampleTestCases }} Sample + {{ p.totalTestCases - p.sampleTestCases }} Hidden
                </span>
              </td>
              <td style="text-align: right;">
                <div style="display: inline-flex; gap: 0.4rem;">
                  <button class="btn btn-secondary btn-sm" @click="openPreview(p.problemId)">Xem đề</button>
                  <router-link :to="`/problems/${p.problemId}/edit`" class="btn btn-primary btn-sm">Chỉnh sửa</router-link>
                  <button class="btn btn-danger btn-sm" @click="removeProblem(p)">Xóa</button>
                </div>
              </td>
            </tr>
            <tr v-if="problems.length === 0">
              <td colspan="7" class="empty-state">
                <h3>Không có bài tập nào khớp bộ lọc</h3>
                <div>Hãy điều chỉnh tiêu chí tìm kiếm hoặc soạn bài tập C/C++ mới.</div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal Xem nhanh Đề bài -->
    <div v-if="previewProblem" class="modal-backdrop" @click.self="previewProblem = null">
      <div class="modal-panel">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1rem;">
          <div>
            <div style="display: flex; gap: 0.5rem; align-items: center; margin-bottom: 0.35rem;">
              <code><strong>{{ previewProblem.problemCode }}</strong></code>
              <span class="badge" :class="`subj-${previewProblem.subjectArea}`">{{ previewProblem.subjectDisplayName }}</span>
              <span class="badge" :class="`badge-${previewProblem.difficulty}`">{{ previewProblem.difficulty }}</span>
            </div>
            <h3 style="margin: 0; font-size: 1.3rem;">{{ previewProblem.title }}</h3>
            <div style="font-size: 0.82rem; color: var(--text-muted); margin-top: 0.2rem;">
              Giới hạn thời gian: {{ previewProblem.timeLimitMs }} ms • Bộ nhớ: {{ previewProblem.memoryLimitMb }} MB • Tổng {{ previewProblem.testCases.length }} test cases
            </div>
          </div>
          <div style="display: flex; gap: 0.45rem;">
            <router-link :to="`/problems/${previewProblem.problemId}/edit`" class="btn btn-primary btn-sm">Mở trình sửa đề</router-link>
            <button class="btn btn-secondary btn-sm" @click="previewProblem = null">Đóng</button>
          </div>
        </div>

        <div style="white-space: pre-line; margin-bottom: 1rem; padding: 0.9rem 1rem; background: var(--bg-subtle); border-radius: 8px; border: 1px solid var(--border);">
          {{ previewProblem.description }}
        </div>

        <div class="grid-2">
          <div>
            <strong style="font-size: 0.85rem;">Định dạng Input (stdin):</strong>
            <div style="white-space: pre-line; font-size: 0.88rem; margin-top: 0.25rem;">{{ previewProblem.inputFormat }}</div>
          </div>
          <div>
            <strong style="font-size: 0.85rem;">Định dạng Output (stdout):</strong>
            <div style="white-space: pre-line; font-size: 0.88rem; margin-top: 0.25rem;">{{ previewProblem.outputFormat }}</div>
          </div>
        </div>

        <div v-if="previewProblem.constraintsInfo" style="margin-top: 0.9rem;">
          <strong style="font-size: 0.85rem;">Ràng buộc (Constraints):</strong>
          <pre class="code-block">{{ previewProblem.constraintsInfo }}</pre>
        </div>
      </div>
    </div>
  </LecturerLayout>
</template>
