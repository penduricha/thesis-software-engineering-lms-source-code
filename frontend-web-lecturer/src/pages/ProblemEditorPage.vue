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
import { useToast } from '@/composables/useToast';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const problemId = computed(() => (route.params.problemId ? Number(route.params.problemId) : null));
const isEdit = computed(() => problemId.value !== null);

const cmExtensions = [cpp(), oneDark];
const viewMode = ref('edit'); // 'edit' | 'preview'
const saving = ref(false);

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

const sampleCasesOnly = computed(() => form.value.testCases.filter((tc) => tc.sample));
const hiddenCasesCount = computed(() => form.value.testCases.filter((tc) => !tc.sample).length);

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
    toast.error(extractErrorMessage(err));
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

function duplicateTestCase(index) {
  const src = form.value.testCases[index];
  form.value.testCases.splice(index + 1, 0, {
    orderIndex: index + 2,
    stdinData: src.stdinData,
    expectedOutput: src.expectedOutput,
    sample: false,
    explanation: ''
  });
  reindexTestCases();
}

function removeTestCase(index) {
  if (form.value.testCases.length <= 1) return;
  form.value.testCases.splice(index, 1);
  reindexTestCases();
}

function reindexTestCases() {
  form.value.testCases.forEach((tc, idx) => {
    tc.orderIndex = idx + 1;
  });
}

async function runReferenceCheck() {
  dryRunning.value = true;
  dryRunResult.value = null;
  try {
    const { data } = await api.post('/problems/dry-run', {
      language: dryRunLang.value,
      sourceCode: dryRunCode.value,
      timeLimitMs: form.value.timeLimitMs,
      memoryLimitMb: form.value.memoryLimitMb,
      testCases: form.value.testCases.map((tc, idx) => ({
        ...tc,
        orderIndex: idx + 1
      }))
    });
    dryRunResult.value = data;
    if (data.overallVerdict === 'AC') {
      toast.success(`Kiểm chứng hoàn tất: Đạt AC trên toàn bộ ${data.totalTestCount}/${data.totalTestCount} bộ test!`);
    } else {
      toast.info(`Kết quả chạy kiểm chứng: ${data.overallVerdict} (${data.passedTestCount}/${data.totalTestCount} test).`);
    }
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    dryRunning.value = false;
  }
}

async function saveProblem() {
  if (sampleCasesOnly.value.length === 0) {
    const proceed = await toast.confirmAction({
      title: 'Chưa có Sample Test công khai',
      message: 'Bài tập này hiện chưa đánh dấu bộ Sample Test nào để sinh viên đối chiếu đề bài. Bạn vẫn muốn lưu chứ?',
      confirmText: 'Vẫn lưu bài tập'
    });
    if (!proceed) return;
  }

  saving.value = true;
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
      toast.success('Đã cập nhật đề bài và bộ kiểm thử thành công.');
    } else {
      await api.post('/problems', payload);
      toast.success(`Đã lưu bài tập [${payload.problemCode.toUpperCase()}] vào Ngân hàng.`);
      router.push('/problems');
    }
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    saving.value = false;
  }
}

onMounted(loadExistingProblem);
</script>

<template>
  <LecturerLayout>
    <div class="breadcrumb">
      <router-link to="/problems">Ngân hàng bài tập C/C++</router-link>
      <span>/</span>
      <span>{{ isEdit ? `Chỉnh sửa ${form.problemCode}` : 'Soạn đề mới' }}</span>
    </div>

    <div class="page-header">
      <div>
        <h1>{{ isEdit ? 'Chỉnh Sửa Đề Bài C/C++' : 'Biên Soạn Bài Tập C/C++ Mới' }}</h1>
        <div class="page-subtitle">
          Thiết kế đặc tả vào/ra chuẩn <code>stdin/stdout</code> và kiểm chứng trực tiếp với trình biên dịch <code>gcc/g++</code>
        </div>
      </div>

      <div style="display: flex; align-items: center; gap: 0.75rem; flex-wrap: wrap;">
        <div class="segmented-tabs">
          <button type="button" class="seg-btn" :class="{ active: viewMode === 'edit' }" @click="viewMode = 'edit'">
            Chế độ Soạn thảo
          </button>
          <button type="button" class="seg-btn" :class="{ active: viewMode === 'preview' }" @click="viewMode = 'preview'">
            Xem trước góc nhìn Sinh viên
          </button>
        </div>
        <router-link to="/problems" class="btn btn-secondary">Quay lại</router-link>
      </div>
    </div>

    <!-- Chế độ Xem trước góc nhìn Sinh viên -->
    <div v-if="viewMode === 'preview'" class="card" style="max-width: 880px;">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.6rem;">
        <h2 style="margin: 0; font-size: 1.35rem;">
          [{{ form.problemCode || 'MÃ_BÀI' }}] {{ form.title || 'Tiêu đề bài toán chưa nhập' }}
        </h2>
        <span class="badge" :class="`badge-${form.difficulty}`">{{ form.difficulty }}</span>
      </div>
      <div style="font-size: 0.84rem; color: var(--text-muted); padding-bottom: 0.9rem; margin-bottom: 1rem; border-bottom: 1px solid var(--border);">
        ⏱ Giới hạn thời gian: <strong>{{ form.timeLimitMs }} ms</strong> •
        💾 Giới hạn bộ nhớ: <strong>{{ form.memoryLimitMb }} MB</strong> •
        Đầu vào: <code>stdin</code> • Đầu ra: <code>stdout</code> •
        Hiển thị {{ sampleCasesOnly.length }} ví dụ mẫu (ẩn {{ hiddenCasesCount }} bộ test chấm điểm)
      </div>

      <div style="white-space: pre-line; margin-bottom: 1.2rem;">{{ form.description || '(Chưa có nội dung mô tả bài toán)' }}</div>

      <h4 style="margin: 0.9rem 0 0.3rem;">Định dạng dữ liệu vào (Input)</h4>
      <div style="white-space: pre-line;">{{ form.inputFormat || '(Chưa nhập định dạng Input)' }}</div>

      <h4 style="margin: 0.9rem 0 0.3rem;">Định dạng dữ liệu ra (Output)</h4>
      <div style="white-space: pre-line;">{{ form.outputFormat || '(Chưa nhập định dạng Output)' }}</div>

      <template v-if="form.constraintsInfo">
        <h4 style="margin: 0.9rem 0 0.3rem;">Ràng buộc (Constraints)</h4>
        <pre class="code-block">{{ form.constraintsInfo }}</pre>
      </template>

      <div v-for="(st, idx) in sampleCasesOnly" :key="idx" style="margin-top: 1.15rem;">
        <strong>Ví dụ mẫu #{{ idx + 1 }}</strong>
        <div class="grid-2" style="margin-top: 0.35rem;">
          <div>
            <div style="font-size: 0.78rem; font-weight: 600; color: var(--text-muted);">Sample Input</div>
            <pre class="code-block">{{ st.stdinData || '(Trống)' }}</pre>
          </div>
          <div>
            <div style="font-size: 0.78rem; font-weight: 600; color: var(--text-muted);">Sample Output</div>
            <pre class="code-block">{{ st.expectedOutput || '(Trống)' }}</pre>
          </div>
        </div>
        <div v-if="st.explanation" style="font-size: 0.85rem; color: var(--text-secondary);">
          <em>Giải thích:</em> {{ st.explanation }}
        </div>
      </div>
    </div>

    <!-- Chế độ Soạn thảo Đề bài -->
    <form v-else @submit.prevent="saveProblem">
      <div class="card">
        <h3 style="margin-top: 0; margin-bottom: 1rem;">1. Định danh bài toán & Giới hạn tài nguyên</h3>
        <div class="grid-3">
          <div class="form-group">
            <label>Mã bài định danh (Unique Code)</label>
            <input v-model="form.problemCode" class="input" placeholder="VD: DSA005" required />
          </div>
          <div class="form-group">
            <label>Nhóm học phần</label>
            <select v-model="form.subjectArea" class="select">
              <option v-for="s in SUBJECT_AREAS" :key="s.value" :value="s.value">{{ s.label }}</option>
            </select>
          </div>
          <div class="form-group">
            <label>Mức độ khó</label>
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
            <label>Giới hạn thời gian chạy (ms)</label>
            <input v-model.number="form.timeLimitMs" type="number" min="100" max="15000" step="100" class="input" required />
          </div>
          <div class="form-group">
            <label>Giới hạn bộ nhớ RAM (MB)</label>
            <input v-model.number="form.memoryLimitMb" type="number" min="16" max="1024" step="16" class="input" required />
          </div>
        </div>

        <div class="form-group">
          <label>Nội dung phát biểu bài toán</label>
          <textarea v-model="form.description" rows="5" class="textarea" placeholder="Mô tả rõ bài toán, ngữ cảnh và yêu cầu cần giải quyết..." required />
        </div>

        <div class="grid-3">
          <div class="form-group" style="margin-bottom: 0;">
            <label>Định dạng dữ liệu vào (stdin)</label>
            <textarea v-model="form.inputFormat" rows="3" class="textarea" placeholder="Mô tả từng dòng dữ liệu đầu vào..." required />
          </div>
          <div class="form-group" style="margin-bottom: 0;">
            <label>Định dạng dữ liệu ra (stdout)</label>
            <textarea v-model="form.outputFormat" rows="3" class="textarea" placeholder="Mô tả kết quả cần in ra màn hình..." required />
          </div>
          <div class="form-group" style="margin-bottom: 0;">
            <label>Giới hạn & Ràng buộc dữ liệu</label>
            <textarea v-model="form.constraintsInfo" rows="3" class="textarea mono" placeholder="1 <= N <= 200,000&#10;-10^9 <= A[i] <= 10^9" />
          </div>
        </div>
      </div>

      <!-- Bộ Kiểm Thử -->
      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: 1rem; flex-wrap: wrap;">
          <div>
            <h3 style="margin: 0;">2. Bộ Kiểm Thử Chấm Tự Động ({{ form.testCases.length }} tests)</h3>
            <div style="font-size: 0.82rem; color: var(--text-muted);">
              Hiện có <strong>{{ sampleCasesOnly.length }} Sample Test</strong> (hiển thị cho SV) và <strong>{{ hiddenCasesCount }} Hidden Test</strong> (ẩn hoàn toàn khi thi)
            </div>
          </div>
          <div style="display: flex; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary btn-sm" @click="addTestCase(true)">+ Thêm Sample Test</button>
            <button type="button" class="btn btn-primary btn-sm" @click="addTestCase(false)">+ Thêm Hidden Test</button>
          </div>
        </div>

        <div
          v-for="(tc, idx) in form.testCases"
          :key="idx"
          style="border: 1px solid var(--border); border-radius: 10px; padding: 1rem 1.15rem; margin-bottom: 0.85rem;"
          :style="tc.sample ? 'background: #f0f9ff; border-color: #bae6fd;' : 'background: var(--bg-subtle);'"
        >
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.65rem; flex-wrap: wrap; gap: 0.5rem;">
            <div style="display: flex; align-items: center; gap: 0.75rem;">
              <span class="badge" :class="tc.sample ? 'subj-INTRO_PROG' : 'badge-ENDED'">
                Test #{{ idx + 1 }} • {{ tc.sample ? 'Sample (Công khai)' : 'Hidden (Ẩn)' }}
              </span>
              <label style="display: inline-flex; align-items: center; gap: 0.35rem; font-size: 0.83rem; cursor: pointer; color: var(--text-secondary);">
                <input v-model="tc.sample" type="checkbox" />
                Đặt làm Sample Test mẫu
              </label>
            </div>
            <div style="display: flex; gap: 0.4rem;">
              <button type="button" class="btn btn-secondary btn-sm" @click="duplicateTestCase(idx)">Nhân bản</button>
              <button
                v-if="form.testCases.length > 1"
                type="button"
                class="btn btn-danger btn-sm"
                @click="removeTestCase(idx)"
              >
                Xóa
              </button>
            </div>
          </div>

          <div class="grid-2">
            <div class="form-group" style="margin-bottom: 0.5rem;">
              <label>Dữ liệu vào (stdin)</label>
              <textarea v-model="tc.stdinData" rows="3" class="textarea mono" placeholder="Nhập dữ liệu chuẩn stdin..." />
            </div>
            <div class="form-group" style="margin-bottom: 0.5rem;">
              <label>Đầu ra chuẩn mong đợi (stdout)</label>
              <textarea v-model="tc.expectedOutput" rows="3" class="textarea mono" placeholder="Nhập kết quả mong đợi..." required />
            </div>
          </div>

          <div v-if="tc.sample" class="form-group" style="margin-bottom: 0;">
            <label>Giải thích minh họa cho sinh viên (tùy chọn)</label>
            <input v-model="tc.explanation" class="input" placeholder="Giải thích ngắn gọn vì sao ra kết quả trên..." />
          </div>
        </div>
      </div>

      <!-- Dry-Run Validator -->
      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: 0.85rem; flex-wrap: wrap;">
          <div>
            <h3 style="margin: 0;">3. Xác Thực Bộ Test Bằng Lời Giải Chuẩn C/C++ (Dry-Run)</h3>
            <div style="font-size: 0.82rem; color: var(--text-muted);">
              Biên dịch trực tiếp bằng <code>gcc/g++</code> trên máy chủ để đảm bảo mọi Expected Output đều chính xác tuyệt đối trước khi xuất bản
            </div>
          </div>
          <div style="display: flex; gap: 0.55rem; align-items: center;">
            <select v-model="dryRunLang" class="select" style="width: 155px;">
              <option value="CPP">C++17 (g++ -O2)</option>
              <option value="C">C11 (gcc -O2)</option>
            </select>
            <button type="button" class="btn btn-primary" :disabled="dryRunning" @click="runReferenceCheck">
              {{ dryRunning ? 'Đang biên dịch & chấm...' : '▶ Chạy kiểm chứng bộ test' }}
            </button>
          </div>
        </div>

        <Codemirror
          v-model="dryRunCode"
          :style="{ height: '250px', borderRadius: '10px', overflow: 'hidden' }"
          :autofocus="false"
          :indent-with-tab="true"
          :tab-size="4"
          :extensions="cmExtensions"
        />

        <div v-if="dryRunResult" style="margin-top: 1rem; padding-top: 1rem; border-top: 1px solid var(--border);">
          <div style="display: flex; align-items: center; gap: 0.7rem; margin-bottom: 0.75rem;">
            <strong>Kết quả tổng hợp:</strong>
            <span class="badge" :class="`verdict-${dryRunResult.overallVerdict}`">{{ dryRunResult.overallVerdict }}</span>
            <span style="font-size: 0.88rem;">
              Vượt qua <strong>{{ dryRunResult.passedTestCount }} / {{ dryRunResult.totalTestCount }}</strong> test •
              Thời gian cực đại: <strong>{{ dryRunResult.maxExecutionTimeMs }} ms</strong>
            </span>
          </div>

          <pre v-if="dryRunResult.compileMessage" class="code-block">{{ dryRunResult.compileMessage }}</pre>

          <div v-if="dryRunResult.caseResults?.length" class="table-wrap">
            <table class="table">
              <thead>
                <tr>
                  <th>Test #</th>
                  <th>Trạng thái</th>
                  <th>Thời gian chạy</th>
                  <th>Stdout sinh ra từ lời giải</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="cr in dryRunResult.caseResults" :key="cr.orderIndex">
                  <td><strong>Test #{{ cr.orderIndex }}</strong></td>
                  <td><span class="badge" :class="`verdict-${cr.verdict}`">{{ cr.verdict }}</span></td>
                  <td>{{ cr.executionTimeMs }} ms</td>
                  <td><code>{{ cr.outputPreview || '(Trống)' }}</code></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div style="display: flex; justify-content: flex-end; gap: 0.75rem; margin-bottom: 2.5rem;">
        <router-link to="/problems" class="btn btn-secondary">Hủy thay đổi</router-link>
        <button type="submit" class="btn btn-success" :disabled="saving">
          {{ saving ? 'Đang lưu bài tập...' : (isEdit ? 'Lưu Cập Nhật Bài Tập' : 'Xuất Bản Vào Ngân Hàng Đề') }}
        </button>
      </div>
    </form>
  </LecturerLayout>
</template>
