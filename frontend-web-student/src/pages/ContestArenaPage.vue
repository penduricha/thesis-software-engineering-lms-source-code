<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { useToast } from '@/composables/useToast';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const contestId = computed(() => Number(route.params.contestId));

const cmExtensions = [cpp(), oneDark];

const contestDetail = ref(null);
const activeProblem = ref(null);
const language = ref('CPP');
const sourceCode = ref('');
const customStdin = ref('');

const editorFontSize = ref(14);
const focusEditorOnly = ref(false);
const activeConsoleTab = ref('stdin'); // 'stdin' | 'run' | 'verdict' | 'history'

const draftsMap = ref({});
const contestSubmissions = ref([]);
const lastAutoSaveTime = ref('');

const runningCustom = ref(false);
const submittingOfficial = ref(false);
const savingDraft = ref(false);

const customRunResult = ref(null);
const latestSubmissionDetail = ref(null);
const copiedSampleIdx = ref(-1);

const remainingSec = ref(0);
let tickInterval = null;
let autoSaveTimer = null;
let suppressDraftWatch = false;

function normalizeIcpcOutput(raw) {
  if (!raw) return '';
  const lines = raw.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n').map((l) => l.replace(/\s+$/, ''));
  while (lines.length > 0 && lines[lines.length - 1] === '') {
    lines.pop();
  }
  return lines.join('\n');
}

const matchedSampleForCustomStdin = computed(() => {
  const samples = activeProblem.value?.sampleTestCases || [];
  const normIn = normalizeIcpcOutput(customStdin.value);
  for (let i = 0; i < samples.length; i++) {
    if (normalizeIcpcOutput(samples[i].stdinData) === normIn) {
      return { index: i + 1, sample: samples[i] };
    }
  }
  return null;
});

const customRunDisplayStatus = computed(() => {
  if (!customRunResult.value) return null;
  const v = customRunResult.value.verdict;
  if (v !== 'AC' && v !== 'OK') {
    return { label: v, badgeClass: `verdict-${v}`, expectedSample: null };
  }
  const matched = matchedSampleForCustomStdin.value;
  if (matched) {
    const ok = normalizeIcpcOutput(customRunResult.value.stdout) === normalizeIcpcOutput(matched.sample.expectedOutput);
    return ok
      ? { label: `✓ Khớp Mẫu #${matched.index}`, badgeClass: 'verdict-AC', expectedSample: matched.sample.expectedOutput }
      : { label: `✗ Lệch Mẫu #${matched.index}`, badgeClass: 'verdict-WA', expectedSample: matched.sample.expectedOutput };
  }
  return { label: '✓ Chạy xong (Exit 0)', badgeClass: 'badge-ENDED', expectedSample: null };
});

const solvedCount = computed(() =>
  (contestDetail.value?.problems || []).filter((p) => p.solvedByMe).length
);

const isOpenPractice = computed(() =>
  contestDetail.value?.contest?.contestType === 'PRACTICE' && remainingSec.value > 172800
);

const timerClass = computed(() => {
  if (isOpenPractice.value) return 'timer-badge';
  if (remainingSec.value <= 300) return 'timer-badge timer-critical';
  if (remainingSec.value <= 900) return 'timer-badge timer-warning';
  return 'timer-badge';
});

const formattedCountdown = computed(() => {
  if (isOpenPractice.value) {
    return 'Luyện tập mở';
  }
  const s = Math.max(0, remainingSec.value);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = s % 60;
  const pad = (n) => String(n).padStart(2, '0');
  return `${pad(h)}:${pad(m)}:${pad(sec)}`;
});

async function initializeArena() {
  try {
    const [detailRes, draftsRes, subsRes] = await Promise.all([
      api.get(`/contests/${contestId.value}`),
      api.get(`/contests/${contestId.value}/drafts`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    contestDetail.value = detailRes.data;
    remainingSec.value = detailRes.data.remainingSeconds ?? 0;

    if (!detailRes.data.contest.joined && detailRes.data.contest.passwordProtected) {
      toast.info('Vui lòng nhập mật khẩu phòng thi để bắt đầu.');
      router.push('/contests');
      return;
    }

    const dMap = {};
    for (const d of draftsRes.data) {
      dMap[`${d.problemId}_${d.language}`] = d.sourceCode;
    }
    draftsMap.value = dMap;
    contestSubmissions.value = subsRes.data;

    if (!detailRes.data.contest.allowCpp && detailRes.data.contest.allowC) {
      language.value = 'C';
    }

    if (detailRes.data.problems.length > 0) {
      await selectProblem(detailRes.data.problems[0].problemId);
    }
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function selectProblem(problemId) {
  customRunResult.value = null;
  latestSubmissionDetail.value = null;
  try {
    const { data } = await api.get(`/contests/${contestId.value}/problems/${problemId}`);
    activeProblem.value = data;
    customStdin.value = data.sampleTestCases?.[0]?.stdinData || '';
    activeConsoleTab.value = 'stdin';
    loadEditorBuffer();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function defaultStarterForCurrentLang() {
  if (!activeProblem.value) return '';
  return language.value === 'C'
    ? activeProblem.value.starterCodeC || '#include <stdio.h>\n\nint main(void) {\n    return 0;\n}\n'
    : activeProblem.value.starterCodeCpp || '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    return 0;\n}\n';
}

function loadEditorBuffer() {
  if (!activeProblem.value) return;
  suppressDraftWatch = true;
  const key = `${activeProblem.value.problemId}_${language.value}`;
  sourceCode.value = draftsMap.value[key] || defaultStarterForCurrentLang();
  setTimeout(() => { suppressDraftWatch = false; }, 50);
}

function handleLanguageChange() {
  loadEditorBuffer();
}

async function resetToStarterCode() {
  const ok = await toast.confirmAction({
    title: 'Khôi phục khung code mẫu?',
    message: 'Mã nguồn hiện tại trong khung soạn thảo của bài này sẽ được đặt lại về khung chuẩn ban đầu.',
    confirmText: 'Đặt lại code',
    danger: true
  });
  if (!ok) return;
  sourceCode.value = defaultStarterForCurrentLang();
  await saveDraftQuietly(true);
}

// Tự động lưu nháp sau 2.2 giây ngừng gõ phím
watch(sourceCode, () => {
  if (suppressDraftWatch || !activeProblem.value) return;
  if (autoSaveTimer) clearTimeout(autoSaveTimer);
  autoSaveTimer = setTimeout(() => {
    saveDraftQuietly(false);
  }, 2200);
});

async function saveDraftQuietly(showNotice = false) {
  if (!activeProblem.value || !sourceCode.value.trim()) return;
  savingDraft.value = true;
  try {
    await api.put(`/contests/${contestId.value}/drafts`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value
    });
    draftsMap.value[`${activeProblem.value.problemId}_${language.value}`] = sourceCode.value;
    const now = new Date();
    lastAutoSaveTime.value = now.toTimeString().slice(0, 8);
    if (showNotice) {
      toast.success('Đã lưu nháp mã nguồn lên máy chủ.');
    }
  } catch {
    // Giữ trải nghiệm gõ code liền mạch nếu mạng chập chờn
  } finally {
    savingDraft.value = false;
  }
}

async function runWithCustomInput() {
  if (!activeProblem.value || runningCustom.value) return;
  runningCustom.value = true;
  customRunResult.value = null;
  activeConsoleTab.value = 'run';
  await saveDraftQuietly(false);
  try {
    const { data } = await api.post(`/contests/${contestId.value}/run`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value,
      stdinData: customStdin.value
    });
    customRunResult.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    runningCustom.value = false;
  }
}

async function runSampleDirectly(sampleInput) {
  customStdin.value = sampleInput || '';
  await runWithCustomInput();
}

async function copySampleInput(sampleInput, idx) {
  try {
    await navigator.clipboard.writeText(sampleInput || '');
    copiedSampleIdx.value = idx;
    setTimeout(() => { copiedSampleIdx.value = -1; }, 1800);
  } catch {
    customStdin.value = sampleInput || '';
  }
}

async function submitOfficialSolution() {
  if (!activeProblem.value || submittingOfficial.value || remainingSec.value <= 0) return;
  submittingOfficial.value = true;
  latestSubmissionDetail.value = null;
  activeConsoleTab.value = 'verdict';
  try {
    const { data } = await api.post(`/contests/${contestId.value}/submissions`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value
    });
    latestSubmissionDetail.value = data;
    if (data.summary.verdict === 'AC') {
      toast.success(`Chúc mừng! Bài ${data.summary.problemLabel} đạt AC (${data.summary.passedTestCount}/${data.summary.totalTestCount} test)!`);
    } else {
      toast.info(`Kết quả chấm bài ${data.summary.problemLabel}: ${data.summary.verdict}`);
    }
    const [detailRes, subsRes] = await Promise.all([
      api.get(`/contests/${contestId.value}`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    contestDetail.value = detailRes.data;
    remainingSec.value = detailRes.data.remainingSeconds ?? remainingSec.value;
    contestSubmissions.value = subsRes.data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    submittingOfficial.value = false;
  }
}

async function restorePastSubmission(submissionId) {
  try {
    const { data } = await api.get(`/submissions/${submissionId}`);
    if (data.summary.problemId !== activeProblem.value?.problemId) {
      await selectProblem(data.summary.problemId);
    }
    language.value = data.summary.language;
    sourceCode.value = data.sourceCode;
    toast.success(`Đã nạp lại mã nguồn từ lượt nộp #${submissionId} vào Editor.`);
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function handleGlobalKeydown(e) {
  if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key === 'Enter') {
    e.preventDefault();
    submitOfficialSolution();
  } else if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
    e.preventDefault();
    runWithCustomInput();
  }
}

onMounted(() => {
  initializeArena();
  window.addEventListener('keydown', handleGlobalKeydown);
  tickInterval = setInterval(() => {
    if (remainingSec.value > 0) {
      remainingSec.value -= 1;
    }
  }, 1000);
});

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleGlobalKeydown);
  if (tickInterval) clearInterval(tickInterval);
  if (autoSaveTimer) clearTimeout(autoSaveTimer);
});
</script>

<template>
  <StudentLayout :fluid="true">
    <!-- Thanh điều hành phòng thi ICPC cố định phía trên -->
    <div v-if="contestDetail" class="arena-header-bar">
      <div style="display: flex; justify-content: space-between; align-items: center; gap: 0.75rem; flex-wrap: wrap;">
        <div style="display: flex; align-items: center; gap: 0.75rem; flex-wrap: wrap;">
          <router-link to="/contests" class="btn btn-secondary btn-sm">← Rời phòng</router-link>
          <div>
            <div style="font-weight: 700; font-size: 1.02rem; line-height: 1.25;">
              {{ contestDetail.contest.title }}
            </div>
            <div style="font-size: 0.76rem; color: var(--text-muted);">
              Tiến độ giải của bạn: <strong style="color: var(--success);">{{ solvedCount }} / {{ contestDetail.problems.length }} bài đạt AC</strong> •
              Phạt sai: +{{ contestDetail.contest.penaltyMinutes }}p (lỗi biên dịch CE không phạt)
            </div>
          </div>
        </div>

        <div style="display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap;">
          <button class="btn btn-secondary btn-sm" @click="focusEditorOnly = !focusEditorOnly">
            {{ focusEditorOnly ? '◫ Hiện lại Đề bài' : '⛶ Mở rộng Khung Code' }}
          </button>
          <span :class="timerClass" title="Thời gian làm bài còn lại được đồng bộ từ máy chủ">
            ⏱ {{ formattedCountdown }}
          </span>
          <router-link :to="`/contests/${contestId}/scoreboard`" class="btn btn-primary btn-sm">
            🏆 Bảng Xếp Hạng ICPC
          </router-link>
        </div>
      </div>

      <!-- Dải chọn bài tập A, B, C, D... -->
      <div class="problem-tabs">
        <button
          v-for="p in contestDetail.problems"
          :key="p.problemId"
          class="problem-pill"
          :class="{
            active: activeProblem?.problemId === p.problemId,
            solved: p.solvedByMe,
            attempted: !p.solvedByMe && p.myAttempts > 0
          }"
          @click="selectProblem(p.problemId)"
        >
          <span>Bài {{ p.problemLabel }}: {{ p.title }}</span>
          <span v-if="p.solvedByMe">✓</span>
          <span v-else-if="p.myAttempts > 0" style="font-size: 0.72rem; opacity: 0.85;">({{ p.myAttempts }})</span>
        </button>
      </div>
    </div>

    <!-- Không gian làm việc IDE 2 cột -->
    <div v-if="activeProblem" class="arena-split" :class="{ 'focus-editor': focusEditorOnly }">
      <!-- Cột trái: Đề bài & Sample Test tương tác 1 chạm -->
      <div v-show="!focusEditorOnly" class="card statement-pane">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 0.75rem; margin-bottom: 0.45rem;">
          <h2 style="margin: 0; font-size: 1.24rem; letter-spacing: -0.015em;">
            Bài {{ activeProblem.problemLabel }}. {{ activeProblem.title }}
          </h2>
          <span class="badge" :class="`badge-${activeProblem.difficulty}`">{{ activeProblem.difficulty }}</span>
        </div>

        <div style="display: flex; gap: 0.9rem; flex-wrap: wrap; font-size: 0.8rem; color: var(--text-muted); padding-bottom: 0.8rem; margin-bottom: 0.95rem; border-bottom: 1px solid var(--border);">
          <span>⏱ Time Limit: <strong>{{ activeProblem.timeLimitMs }} ms</strong></span>
          <span>💾 Memory Limit: <strong>{{ activeProblem.memoryLimitMb }} MB</strong></span>
          <span>⇄ Chuẩn vào/ra: <code>stdin / stdout</code></span>
        </div>

        <div style="white-space: pre-line; font-size: 0.93rem; margin-bottom: 1.15rem;">{{ activeProblem.description }}</div>

        <h4 style="margin: 0.85rem 0 0.3rem; font-size: 0.92rem; color: var(--primary);">Định dạng dữ liệu vào (Input)</h4>
        <div style="white-space: pre-line; font-size: 0.9rem;">{{ activeProblem.inputFormat }}</div>

        <h4 style="margin: 0.85rem 0 0.3rem; font-size: 0.92rem; color: var(--primary);">Định dạng dữ liệu ra (Output)</h4>
        <div style="white-space: pre-line; font-size: 0.9rem;">{{ activeProblem.outputFormat }}</div>

        <template v-if="activeProblem.constraintsInfo">
          <h4 style="margin: 0.85rem 0 0.3rem; font-size: 0.92rem; color: var(--primary);">Giới hạn & Ràng buộc</h4>
          <div class="sample-box">{{ activeProblem.constraintsInfo }}</div>
        </template>

        <!-- Danh sách Sample Test Cases -->
        <div
          v-for="(st, idx) in activeProblem.sampleTestCases"
          :key="idx"
          style="margin-top: 1.15rem; padding: 0.85rem 0.95rem; border-radius: 10px; background: var(--bg-subtle); border: 1px solid var(--border);"
        >
          <div style="display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; margin-bottom: 0.45rem; flex-wrap: wrap;">
            <strong style="font-size: 0.86rem;">Ví dụ mẫu #{{ idx + 1 }}</strong>
            <div style="display: flex; gap: 0.4rem;">
              <button class="btn btn-secondary btn-sm" @click="copySampleInput(st.stdinData, idx)">
                {{ copiedSampleIdx === idx ? '✓ Đã chép' : 'Chép Input' }}
              </button>
              <button class="btn btn-primary btn-sm" :disabled="runningCustom" @click="runSampleDirectly(st.stdinData)">
                ▶ Chạy thử mẫu này
              </button>
            </div>
          </div>

          <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0.65rem;">
            <div>
              <div style="font-size: 0.75rem; font-weight: 700; color: var(--text-muted);">Sample Input</div>
              <div class="sample-box" style="margin-bottom: 0;">{{ st.stdinData || '(Trống)' }}</div>
            </div>
            <div>
              <div style="font-size: 0.75rem; font-weight: 700; color: var(--text-muted);">Sample Output</div>
              <div class="sample-box" style="margin-bottom: 0;">{{ st.expectedOutput }}</div>
            </div>
          </div>

          <div v-if="st.explanation" style="font-size: 0.83rem; color: var(--text-secondary); margin-top: 0.5rem;">
            <em>Giải thích:</em> {{ st.explanation }}
          </div>
        </div>
      </div>

      <!-- Cột phải: Khung soạn thảo C/C++ + Ngăn Console 4 tab -->
      <div>
        <div class="card" style="padding: 0.9rem 1rem; margin-bottom: 0.85rem;">
          <!-- Thanh công cụ Editor -->
          <div style="display: flex; justify-content: space-between; align-items: center; gap: 0.6rem; margin-bottom: 0.65rem; flex-wrap: wrap;">
            <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
              <select v-model="language" class="select" style="width: 178px; padding: 0.4rem 0.65rem; font-size: 0.84rem; font-weight: 600;" @change="handleLanguageChange">
                <option v-if="contestDetail?.contest.allowCpp" value="CPP">C++17 (g++ -O2)</option>
                <option v-if="contestDetail?.contest.allowC" value="C">C11 (gcc -O2 -lm)</option>
              </select>

              <select v-model.number="editorFontSize" class="select" style="width: 88px; padding: 0.4rem 0.55rem; font-size: 0.82rem;" title="Cỡ chữ khung code">
                <option :value="13">13 px</option>
                <option :value="14">14 px</option>
                <option :value="16">16 px</option>
              </select>

              <button class="btn btn-secondary btn-sm" title="Đặt lại về code mẫu ban đầu" @click="resetToStarterCode">
                ↺ Code mẫu
              </button>

              <span v-if="lastAutoSaveTime" style="font-size: 0.74rem; color: var(--text-muted);">
                ☁ Đã lưu {{ lastAutoSaveTime }}
              </span>
            </div>

            <div style="display: flex; gap: 0.45rem; align-items: center; flex-wrap: wrap;">
              <button
                class="btn btn-secondary btn-sm"
                :disabled="runningCustom"
                title="Phím tắt: Ctrl + Enter"
                @click="runWithCustomInput"
              >
                {{ runningCustom ? 'Đang biên dịch...' : '▶ Chạy thử' }}
                <kbd>Ctrl+↵</kbd>
              </button>
              <button
                class="btn btn-success btn-sm"
                :disabled="submittingOfficial || remainingSec <= 0"
                title="Phím tắt: Ctrl + Shift + Enter"
                @click="submitOfficialSolution"
              >
                {{ submittingOfficial ? 'Đang chấm ICPC...' : '🚀 Nộp Bài ICPC' }}
              </button>
            </div>
          </div>

          <!-- CodeMirror 6 C/C++ Editor -->
          <div :style="{ fontSize: `${editorFontSize}px` }">
            <Codemirror
              v-model="sourceCode"
              :style="{ height: '390px', borderRadius: '10px', overflow: 'hidden' }"
              :autofocus="true"
              :indent-with-tab="true"
              :tab-size="4"
              :extensions="cmExtensions"
            />
          </div>
        </div>

        <!-- Ngăn Console đa tab (Custom stdin / Output chạy thử / Kết quả chấm ICPC / Lịch sử) -->
        <div class="card" style="padding: 0.85rem 1.05rem; margin-bottom: 0;">
          <div class="console-tabs">
            <button class="console-tab" :class="{ active: activeConsoleTab === 'stdin' }" @click="activeConsoleTab = 'stdin'">
              Dữ liệu vào (stdin)
            </button>
            <button class="console-tab" :class="{ active: activeConsoleTab === 'run' }" @click="activeConsoleTab = 'run'">
              Kết quả Chạy thử
              <span v-if="customRunDisplayStatus" class="badge" :class="customRunDisplayStatus.badgeClass" style="margin-left: 4px;">
                {{ customRunDisplayStatus.label }}
              </span>
            </button>
            <button class="console-tab" :class="{ active: activeConsoleTab === 'verdict' }" @click="activeConsoleTab = 'verdict'">
              Kết quả Nộp bài ICPC
              <span v-if="latestSubmissionDetail" class="badge" :class="`verdict-${latestSubmissionDetail.summary.verdict}`" style="margin-left: 4px;">
                {{ latestSubmissionDetail.summary.verdict }}
              </span>
            </button>
            <button class="console-tab" :class="{ active: activeConsoleTab === 'history' }" @click="activeConsoleTab = 'history'">
              Lịch sử nộp ({{ contestSubmissions.length }})
            </button>
          </div>

          <!-- Tab 1: Custom Stdin -->
          <div v-if="activeConsoleTab === 'stdin'">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.45rem; flex-wrap: wrap; gap: 0.4rem;">
              <span style="font-size: 0.8rem; color: var(--text-muted);">
                Nhập dữ liệu tùy ý để kiểm tra biên trước khi nộp chính thức (chạy thử không tính phạt ICPC):
              </span>
              <div style="display: flex; gap: 0.35rem;">
                <button
                  v-for="(st, idx) in activeProblem.sampleTestCases"
                  :key="idx"
                  class="btn btn-secondary btn-sm"
                  @click="customStdin = st.stdinData"
                >
                  Nạp Mẫu #{{ idx + 1 }}
                </button>
              </div>
            </div>
            <textarea
              v-model="customStdin"
              rows="4"
              class="textarea mono"
              placeholder="Nhập dữ liệu đầu vào stdin tại đây..."
            />
          </div>

          <!-- Tab 2: Kết quả Chạy thử -->
          <div v-else-if="activeConsoleTab === 'run'">
            <div v-if="runningCustom" style="padding: 1rem 0; color: var(--text-muted); font-size: 0.88rem;">
              Đang biên dịch bằng <code>{{ language === 'C' ? 'gcc -std=c11 -O2' : 'g++ -std=c++17 -O2' }}</code> và thực thi với Custom Input...
            </div>
            <div v-else-if="!customRunResult" style="padding: 1rem 0; color: var(--text-muted); font-size: 0.88rem;">
              Nhấn <strong>"▶ Chạy thử"</strong> (hoặc phím tắt <kbd>Ctrl+Enter</kbd>) để xem kết quả in ra <code>stdout</code>.
            </div>
            <div v-else>
              <div style="display: flex; align-items: center; gap: 0.6rem; margin-bottom: 0.55rem;">
                <span v-if="customRunDisplayStatus" class="badge" :class="customRunDisplayStatus.badgeClass">
                  {{ customRunDisplayStatus.label }}
                </span>
                <span style="font-size: 0.82rem; color: var(--text-muted);">
                  Thời gian thực thi: <strong>{{ customRunResult.executionTimeMs }} ms</strong>
                </span>
              </div>
              <div v-if="customRunResult.compileMessage">
                <div style="font-size: 0.8rem; font-weight: 700; color: var(--danger);">Thông báo trình biên dịch:</div>
                <div class="sample-box">{{ customRunResult.compileMessage }}</div>
              </div>
              <div v-else>
                <div :style="customRunDisplayStatus?.expectedSample ? 'display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 0.7rem;' : ''">
                  <div>
                    <div style="font-size: 0.8rem; font-weight: 700;">Kết quả thực tế trên stdout:</div>
                    <div class="sample-box">{{ customRunResult.stdout || '(Chương trình không in ra dữ liệu nào trên stdout)' }}</div>
                  </div>
                  <div v-if="customRunDisplayStatus?.expectedSample">
                    <div style="font-size: 0.8rem; font-weight: 700; color: var(--text-muted);">Sample Output mong đợi:</div>
                    <div class="sample-box">{{ customRunDisplayStatus.expectedSample }}</div>
                  </div>
                </div>
                <template v-if="customRunResult.stderr">
                  <div style="font-size: 0.8rem; font-weight: 700; color: var(--warning);">Luồng lỗi chuẩn (stderr):</div>
                  <div class="sample-box">{{ customRunResult.stderr }}</div>
                </template>
              </div>
            </div>
          </div>

          <!-- Tab 3: Kết quả Nộp bài ICPC -->
          <div v-else-if="activeConsoleTab === 'verdict'">
            <div v-if="submittingOfficial" style="padding: 1rem 0; color: var(--text-muted); font-size: 0.88rem;">
              Máy chấm đang biên dịch và kiểm tra bài làm của bạn trên toàn bộ Sample & Hidden Test Cases...
            </div>
            <div v-else-if="!latestSubmissionDetail" style="padding: 1rem 0; color: var(--text-muted); font-size: 0.88rem;">
              Nhấn <strong>"🚀 Nộp Bài ICPC"</strong> khi bạn đã sẵn sàng chấm điểm chính thức trên toàn bộ bộ test.
            </div>
            <div v-else>
              <div
                style="padding: 0.85rem 1rem; border-radius: 10px; margin-bottom: 0.75rem;"
                :style="latestSubmissionDetail.summary.verdict === 'AC'
                  ? 'background: #f0fdf4; border: 1px solid #86efac;'
                  : 'background: #fef2f2; border: 1px solid #fecaca;'"
              >
                <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
                  <div>
                    <span class="badge" :class="`verdict-${latestSubmissionDetail.summary.verdict}`" style="font-size: 0.82rem;">
                      {{ latestSubmissionDetail.summary.verdict }} — {{ latestSubmissionDetail.summary.verdictDescription }}
                    </span>
                  </div>
                  <div style="font-size: 0.83rem; font-weight: 600;">
                    Đạt {{ latestSubmissionDetail.summary.passedTestCount }} / {{ latestSubmissionDetail.summary.totalTestCount }} bộ kiểm thử •
                    {{ latestSubmissionDetail.summary.executionTimeMs }} ms
                  </div>
                </div>

                <!-- Thanh tiến độ vượt test trực quan -->
                <div style="height: 7px; background: rgba(15,23,42,0.1); border-radius: 999px; overflow: hidden; margin-top: 0.6rem;">
                  <div
                    style="height: 100%; transition: width 0.3s ease;"
                    :style="{
                      width: `${latestSubmissionDetail.summary.totalTestCount ? (latestSubmissionDetail.summary.passedTestCount * 100) / latestSubmissionDetail.summary.totalTestCount : 0}%`,
                      background: latestSubmissionDetail.summary.verdict === 'AC' ? '#16a34a' : '#dc2626'
                    }"
                  />
                </div>
              </div>

              <div v-if="latestSubmissionDetail.compileMessage">
                <div style="font-size: 0.8rem; font-weight: 700; color: var(--danger);">
                  Lỗi biên dịch (Lưu ý: Lỗi CE không bị cộng 20 phút phạt ICPC):
                </div>
                <div class="sample-box">{{ latestSubmissionDetail.compileMessage }}</div>
              </div>
            </div>
          </div>

          <!-- Tab 4: Lịch sử nộp bài trong phòng & Khôi phục code 1 chạm -->
          <div v-else-if="activeConsoleTab === 'history'">
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Bài</th>
                    <th>Ngôn ngữ</th>
                    <th>Verdict</th>
                    <th>Test đạt</th>
                    <th>Time</th>
                    <th style="text-align: right;">Khôi phục</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="s in contestSubmissions.slice(0, 12)" :key="s.submissionId">
                    <td><code>#{{ s.submissionId }}</code></td>
                    <td><strong>Bài {{ s.problemLabel }}</strong></td>
                    <td><code>{{ s.language }}</code></td>
                    <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
                    <td>{{ s.passedTestCount }}/{{ s.totalTestCount }}</td>
                    <td>{{ s.executionTimeMs }} ms</td>
                    <td style="text-align: right;">
                      <button class="btn btn-secondary btn-sm" @click="restorePastSubmission(s.submissionId)">
                        Nạp vào Editor
                      </button>
                    </td>
                  </tr>
                  <tr v-if="contestSubmissions.length === 0">
                    <td colspan="7" style="text-align: center; color: var(--text-muted); padding: 1.2rem;">
                      Bạn chưa nộp bài nào trong kỳ thi này.
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </div>
  </StudentLayout>
</template>
