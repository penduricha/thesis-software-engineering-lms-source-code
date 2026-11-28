<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import {
  DEFAULT_STARTER_C,
  DEFAULT_STARTER_CPP,
  DIFFICULTIES,
  SUBJECT_AREAS
} from '@/constants/ojConstants';

const route = useRoute();
const router = useRouter();
const problemId = computed(() => route.params.problemId ? Number(route.params.problemId) : null);
const isEdit = computed(() => problemId.value !== null);

const cmExtensions = [cpp(), oneDark];
const saving = ref(false);
const errorMsg = ref('');
const successMsg = ref('');

const form = ref({
  problemCode: '',
  title: '',
  subjectArea: 'INTRO_PROG',
  difficulty: 'EASY',
  description: '',
  inputFormat: '',
  outputFormat: '',
  constraintsInfo: '',
  timeLimitMs: 1000,
  memoryLimitMb: 256,
  starterCodeC: DEFAULT_STARTER_C,
  starterCodeCpp: DEFAULT_STARTER_CPP,
  testCases: [
    { orderIndex: 1, stdinData: '', expectedOutput: '', sample: true, explanation: '' },
    { orderIndex: 2, stdinData: '', expectedOutput: '', sample: false, explanation: '' }
  ]
});

// Bộ kiểm chứng lời giải chuẩn (Dry-Run với gcc/g++, hoàn toàn không dùng AI)
const dryRunLang = ref('CPP');
const dryRunCode = ref(DEFAULT_STARTER_CPP);
const dryRunning = ref(false);
const dryRunResult = ref(null);

async function loadExistingProblem() {
  if (!isEdit.value) return;
  try {
    const { data } = await api.get(`/problems/${problemId.value}`);
    form.value = {
      problemCode: data.problemCode,
      title: data.title,
      subjectArea: data.subjectArea,
      difficulty: data.difficulty,
      description: data.description,
      inputFormat: data.inputFormat,
      outputFormat: data.outputFormat,
      constraintsInfo: data.constraintsInfo || '',
      timeLimitMs: data.timeLimitMs,
      memoryLimitMb: data.memoryLimitMb,
      starterCodeC: data.starterCodeC || DEFAULT_STARTER_C,
      starterCodeCpp: data.starterCodeCpp || DEFAULT_STARTER_CPP,
      testCases: data.testCases.length
        ? data.testCases
        : [{ orderIndex: 1, stdinData: '', expectedOutput: '', sample: true, explanation: '' }]
    };
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

function addTestCase(isSample = false) {
  form.value.testCases.push({
    orderIndex: form.value.testCases.length + 1,
    stdinData: '',
    expectedOutput: '',
    sample: isSample,
    explanation: ''
  });
}

function removeTestCase(index) {
  if (form.value.testCases.length <= 1) return;
  form.value.testCases.splice(index, 1);
  form.value.testCases.forEach((tc, idx) => {
    tc.orderIndex = idx + 1;
  });
}

async function runReferenceCheck() {
  dryRunning.value = true;
  dryRunResult.value = null;
  errorMsg.value = '';
  try {
    const { data } = await api.post('/problems/dry-run', {
      language: dryRunLang.value,
      sourceCode: dryRunCode.value,
      timeLimitMs: form.value.timeLimitMs,
      memoryLimitMb: form.value.memoryLimitMb,
      testCases: form.value.testCases
    });
    dryRunResult.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    dryRunning.value = false;
  }
}

async function saveProblem() {
  saving.value = true;
  errorMsg.value = '';
  successMsg.value = '';
  try {
    const payload = {
      ...form.value,
      testCases: form.value.testCases.map((tc, idx) => ({
        ...tc,
        orderIndex: idx + 1
      }))
    };
    if (isEdit.value) {
      await api.put(`/problems/${problemId.value}`, payload);
      successMsg.value = 'Đã cập nhật bài tập thành công.';
    } else {
      await api.post('/problems', payload);
      router.push('/problems');
    }
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    saving.value = false;
  }
}

onMounted(loadExistingProblem);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>{{ isEdit ? 'Chỉnh Sửa Bài Tập C/C++' : 'Tạo Bài Tập C/C++ Mới' }}</h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Thiết lập nội dung đề bài chuẩn ICPC và bộ kiểm thử stdin/stdout
        </div>
      </div>
      <router-link to="/problems" class="btn btn-secondary">Quay lại Ngân hàng</router-link>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>
    <div v-if="successMsg" class="alert-success">{{ successMsg }}</div>

    <form @submit.prevent="saveProblem">
      <div class="card">
        <h3 style="margin-top: 0;">1. Thông tin chung & Giới hạn tài nguyên</h3>
        <div class="grid-3">
          <div class="form-group">
            <label>Mã bài (Unique Code)</label>
            <input v-model="form.problemCode" class="input" placeholder="VD: DSA005" required />
          </div>
          <div class="form-group">
            <label>Học phần</label>
            <select v-model="form.subjectArea" class="select">
              <option v-for="s in SUBJECT_AREAS" :key="s.value" :value="s.value">{{ s.label }}</option>
            </select>
          </div>
          <div class="form-group">
            <label>Độ khó</label>
            <select v-model="form.difficulty" class="select">
              <option v-for="d in DIFFICULTIES" :key="d.value" :value="d.value">{{ d.label }}</option>
            </select>
          </div>
        </div>

        <div class="grid-3">
          <div class="form-group">
            <label>Tiêu đề bài toán</label>
            <input v-model="form.title" class="input" placeholder="VD: Đường đi ngắn nhất trên lưới" required />
          </div>
          <div class="form-group">
            <label>Giới hạn thời gian (ms)</label>
            <input v-model.number="form.timeLimitMs" type="number" min="100" max="15000" step="100" class="input" required />
          </div>
          <div class="form-group">
            <label>Giới hạn bộ nhớ (MB)</label>
            <input v-model.number="form.memoryLimitMb" type="number" min="16" max="1024" step="16" class="input" required />
          </div>
        </div>

        <div class="form-group">
          <label>Nội dung đề bài</label>
          <textarea v-model="form.description" rows="5" class="textarea" required />
        </div>

        <div class="grid-3">
          <div class="form-group">
            <label>Định dạng dữ liệu vào (stdin)</label>
            <textarea v-model="form.inputFormat" rows="3" class="textarea" required />
          </div>
          <div class="form-group">
            <label>Định dạng dữ liệu ra (stdout)</label>
            <textarea v-model="form.outputFormat" rows="3" class="textarea" required />
          </div>
          <div class="form-group">
            <label>Ràng buộc (Constraints)</label>
            <textarea v-model="form.constraintsInfo" rows="3" class="textarea" placeholder="1 <= N <= 2*10^5" />
          </div>
        </div>
      </div>

      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
          <h3 style="margin: 0;">2. Bộ Kiểm Thử (Sample & Hidden Test Cases)</h3>
          <div style="display: flex; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary btn-sm" @click="addTestCase(true)">+ Thêm Sample Test</button>
            <button type="button" class="btn btn-primary btn-sm" @click="addTestCase(false)">+ Thêm Hidden Test</button>
          </div>
        </div>

        <div
          v-for="(tc, idx) in form.testCases"
          :key="idx"
          style="border: 1px solid var(--border); border-radius: 8px; padding: 1rem; margin-bottom: 0.85rem; background: #f8fafc;"
        >
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.6rem;">
            <div style="display: flex; align-items: center; gap: 0.85rem;">
              <strong>Test #{{ idx + 1 }}</strong>
              <label style="display: inline-flex; align-items: center; gap: 0.35rem; font-size: 0.85rem; cursor: pointer;">
                <input v-model="tc.sample" type="checkbox" />
                Hiển thị công khai làm Sample Test cho sinh viên
              </label>
            </div>
            <button
              v-if="form.testCases.length > 1"
              type="button"
              class="btn btn-danger btn-sm"
              @click="removeTestCase(idx)"
            >
              Xóa test
            </button>
          </div>

          <div class="grid-2">
            <div class="form-group" style="margin-bottom: 0.5rem;">
              <label>Input (stdin)</label>
              <textarea v-model="tc.stdinData" rows="3" class="textarea mono" placeholder="Nhập dữ liệu stdin..." />
            </div>
            <div class="form-group" style="margin-bottom: 0.5rem;">
              <label>Expected Output (stdout)</label>
              <textarea v-model="tc.expectedOutput" rows="3" class="textarea mono" placeholder="Kết quả mong đợi..." required />
            </div>
          </div>
          <div v-if="tc.sample" class="form-group" style="margin-bottom: 0;">
            <label>Giải thích ví dụ (tùy chọn)</label>
            <input v-model="tc.explanation" class="input" placeholder="Giải thích ngắn gọn cho Sample Test..." />
          </div>
        </div>
      </div>

      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem;">
          <div>
            <h3 style="margin: 0;">3. Kiểm Chứng Bộ Test Bằng Lời Giải Chuẩn C/C++ (Dry-Run với gcc/g++)</h3>
            <div style="font-size: 0.83rem; color: var(--text-muted);">
              Biên dịch và chạy thử trực tiếp trên máy chủ để đảm bảo bộ kiểm thử chính xác trước khi lưu
            </div>
          </div>
          <div style="display: flex; gap: 0.5rem; align-items: center;">
            <select v-model="dryRunLang" class="select" style="width: 140px;">
              <option value="C">C11 (gcc)</option>
              <option value="CPP">C++17 (g++)</option>
            </select>
            <button type="button" class="btn btn-secondary" :disabled="dryRunning" @click="runReferenceCheck">
              {{ dryRunning ? 'Đang biên dịch & chấm...' : 'Chạy kiểm chứng bộ test' }}
            </button>
          </div>
        </div>

        <Codemirror
          v-model="dryRunCode"
          :style="{ height: '240px', borderRadius: '8px', overflow: 'hidden' }"
          :autofocus="false"
          :indent-with-tab="true"
          :tab-size="4"
          :extensions="cmExtensions"
        />

        <div v-if="dryRunResult" style="margin-top: 1rem;">
          <div>
            Kết quả tổng:
            <span class="badge" :class="`verdict-${dryRunResult.overallVerdict}`">{{ dryRunResult.overallVerdict }}</span>
            — Vượt qua <strong>{{ dryRunResult.passedTestCount }} / {{ dryRunResult.totalTestCount }}</strong> test
            ({{ dryRunResult.maxExecutionTimeMs }} ms)
          </div>
          <pre v-if="dryRunResult.compileMessage" class="code-block">{{ dryRunResult.compileMessage }}</pre>
        </div>
      </div>

      <div style="display: flex; justify-content: flex-end; gap: 0.75rem; margin-bottom: 2rem;">
        <router-link to="/problems" class="btn btn-secondary">Hủy</router-link>
        <button type="submit" class="btn btn-success" :disabled="saving">
          {{ saving ? 'Đang lưu...' : (isEdit ? 'Lưu Cập Nhật Bài Tập' : 'Lưu Vào Ngân Hàng Bài Tập') }}
        </button>
      </div>
    </form>
  </LecturerLayout>
</template>
