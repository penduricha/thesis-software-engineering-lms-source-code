<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import { EditorView } from '@codemirror/view';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage, getStoredUser } from '@/services/api';
import { useToast } from '@/composables/useToast';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const currentUser = getStoredUser();

const lightEditorTheme = EditorView.theme({
  '&': {
    backgroundColor: '#ffffff',
    color: '#1b2a41'
  },
  '.cm-gutters': {
    backgroundColor: '#f6f9fc',
    color: '#73859d',
    borderRight: '1px solid #e3ebf5'
  },
  '.cm-activeLine': {
    backgroundColor: '#f0f6fc'
  },
  '.cm-activeLineGutter': {
    backgroundColor: '#e8f1fa',
    color: '#004b87',
    fontWeight: '700'
  }
});

const contestId = computed(() => Number(route.params.contestId));

const contestDetail = ref(null);
const activeProblem = ref(null);
const draftsMap = ref({});

const language = ref('CPP');
const sourceCode = ref('');
const editorFontSize = ref(14);
const editorDark = ref(true);
const focusMode = ref(false);

// Bố cục chia khung kéo thả kiểu LeetCode
const leftWidthPct = ref(45);
const editorHeightPct = ref(60);
const consoleCollapsed = ref(false);
const draggingAxis = ref(null);
const workbenchRef = ref(null);
const rightColRef = ref(null);

// Tabs bên trái (Đề bài / Lịch sử nộp / Xếp hạng nhanh)
const leftTab = ref('statement');
const quickScoreboard = ref(null);
const loadingQuickBoard = ref(false);
const historyOnlyActiveProblem = ref(true);

// Ngăn Console bên dưới kiểu LeetCode (Testcase / Kết quả Chạy thử / Kết quả Nộp bài ICPC)
const activeConsoleTab = ref('testcase');
const selectedCaseIdx = ref(0); // 0..n-1 = Sample Case, -1 = Custom Input
const customUserStdin = ref('');
const runningCustom = ref(false);
const customRunResult = ref(null);
const lastRunStdin = ref('');

const submittingOfficial = ref(false);
const latestSubmissionDetail = ref(null);
const contestSubmissions = ref([]);

const savingDraft = ref(false);
const lastSavedTime = ref('');
const copiedSampleIdx = ref(-1);

const remainingSec = ref(0);
let tickInterval = null;
let autoSaveTimer = null;
let suppressDraftWatch = false;

const cmExtensions = computed(() =>
  editorDark.value ? [cpp(), oneDark] : [cpp(), lightEditorTheme]
);

const diffMap = {
  EASY: 'Dễ (Easy)',
  MEDIUM: 'Trung bình (Medium)',
  HARD: 'Khó (Hard)'
};

function normalizeIcpcOutput(raw) {
  if (!raw) return '';
  const lines = raw
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .split('\n')
    .map((l) => l.replace(/\s+$/, ''));
  while (lines.length > 0 && lines[lines.length - 1] === '') {
    lines.pop();
  }
  return lines.join('\n');
}

const sampleCases = computed(() => activeProblem.value?.sampleTestCases || []);

const effectiveStdin = computed(() => {
  if (selectedCaseIdx.value >= 0 && sampleCases.value[selectedCaseIdx.value]) {
    return sampleCases.value[selectedCaseIdx.value].stdinData || '';
  }
  return customUserStdin.value;
});

const matchedSampleForLastRun = computed(() => {
  const normIn = normalizeIcpcOutput(lastRunStdin.value);
  for (let i = 0; i < sampleCases.value.length; i++) {
    if (normalizeIcpcOutput(sampleCases.value[i].stdinData) === normIn) {
      return { index: i + 1, sample: sampleCases.value[i] };
    }
  }
  return null;
});

const customRunDisplayStatus = computed(() => {
  if (!customRunResult.value) return null;
  const v = customRunResult.value.verdict;
  if (v !== 'AC' && v !== 'OK') {
    return {
      label: v === 'CE' ? 'Lỗi Biên Dịch (CE)' : v,
      shortLabel: v,
      badgeClass: `verdict-${v}`,
      tone: 'danger',
      expectedSample: null
    };
  }
  const matched = matchedSampleForLastRun.value;
  if (matched) {
    const ok =
      normalizeIcpcOutput(customRunResult.value.stdout) ===
      normalizeIcpcOutput(matched.sample.expectedOutput);
    return ok
      ? {
          label: `Accepted — Khớp Ví dụ mẫu #${matched.index}`,
          shortLabel: `✓ Mẫu #${matched.index}`,
          badgeClass: 'verdict-AC',
          tone: 'success',
          expectedSample: matched.sample.expectedOutput
        }
      : {
          label: `Chưa khớp Ví dụ mẫu #${matched.index}`,
          shortLabel: `✗ Lệch #${matched.index}`,
          badgeClass: 'verdict-WA',
          tone: 'danger',
          expectedSample: matched.sample.expectedOutput
        };
  }
  return {
    label: 'Chạy hoàn tất (Exit code 0)',
    shortLabel: 'Exit 0',
    badgeClass: 'badge-UPCOMING',
    tone: 'primary',
    expectedSample: null
  };
});

const solvedCount = computed(() =>
  (contestDetail.value?.problems || []).filter((p) => p.solvedByMe).length
);

const activeProblemIndex = computed(() => {
  const probs = contestDetail.value?.problems || [];
  return probs.findIndex((p) => p.problemId === activeProblem.value?.problemId);
});

const activeProblemMeta = computed(() => {
  const probs = contestDetail.value?.problems || [];
  return probs.find((p) => p.problemId === activeProblem.value?.problemId) || null;
});

const displayedSubmissions = computed(() => {
  if (!historyOnlyActiveProblem.value || !activeProblem.value) {
    return contestSubmissions.value;
  }
  return contestSubmissions.value.filter(
    (s) => s.problemId === activeProblem.value.problemId
  );
});

const isOpenPractice = computed(
  () => contestDetail.value?.contest?.contestType === 'PRACTICE' && remainingSec.value > 172800
);

const timerClass = computed(() => {
  if (isOpenPractice.value) return 'timer-badge';
  if (remainingSec.value <= 300) return 'timer-badge timer-critical';
  if (remainingSec.value <= 900) return 'timer-badge timer-warning';
  return 'timer-badge';
});

const formattedCountdown = computed(() => {
  if (isOpenPractice.value) return 'Luyện tập mở';
  const s = Math.max(0, remainingSec.value);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = s % 60;
  const pad = (n) => String(n).padStart(2, '0');
  return `${pad(h)}:${pad(m)}:${pad(sec)}`;
});

const passPercent = computed(() => {
  if (!latestSubmissionDetail.value) return 0;
  const { passedTestCount, totalTestCount } = latestSubmissionDetail.value.summary;
  if (!totalTestCount) return 0;
  return Math.round((passedTestCount / totalTestCount) * 100);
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
    if (data.sampleTestCases?.length > 0) {
      selectedCaseIdx.value = 0;
      customUserStdin.value = data.sampleTestCases[0].stdinData || '';
    } else {
      selectedCaseIdx.value = -1;
      customUserStdin.value = '';
    }
    activeConsoleTab.value = 'testcase';
    loadEditorBuffer();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function stepProblem(delta) {
  const probs = contestDetail.value?.problems || [];
  const nextIdx = activeProblemIndex.value + delta;
  if (nextIdx >= 0 && nextIdx < probs.length) {
    selectProblem(probs[nextIdx].problemId);
  }
}

async function loadQuickScoreboard() {
  loadingQuickBoard.value = true;
  try {
    const { data } = await api.get(`/contests/${contestId.value}/scoreboard`);
    quickScoreboard.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    loadingQuickBoard.value = false;
  }
}

function switchLeftTab(tab) {
  leftTab.value = tab;
  if (tab === 'standings') {
    loadQuickScoreboard();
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
  setTimeout(() => {
    suppressDraftWatch = false;
  }, 50);
}

function handleLanguageChange() {
  loadEditorBuffer();
}

async function resetToStarterCode() {
  const ok = await toast.confirmAction({
    title: 'Khôi phục khung code mẫu?',
    message: 'Mã nguồn đang gõ hiện tại sẽ được thay bằng khung chương trình mẫu của giảng viên.',
    confirmText: 'Khôi phục',
    danger: true
  });
  if (!ok) return;
  sourceCode.value = defaultStarterForCurrentLang();
}

async function saveDraftNow(silent = true) {
  if (!activeProblem.value) return;
  savingDraft.value = true;
  try {
    await api.put(`/contests/${contestId.value}/drafts`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value
    });
    const key = `${activeProblem.value.problemId}_${language.value}`;
    draftsMap.value[key] = sourceCode.value;
    lastSavedTime.value = new Date().toLocaleTimeString('vi-VN');
    if (!silent) toast.success('Đã lưu bản nháp mã nguồn.');
  } catch {
    if (!silent) toast.error('Không thể lưu bản nháp lúc này.');
  } finally {
    savingDraft.value = false;
  }
}

watch(sourceCode, () => {
  if (suppressDraftWatch || !activeProblem.value) return;
  const key = `${activeProblem.value.problemId}_${language.value}`;
  draftsMap.value[key] = sourceCode.value;
  if (autoSaveTimer) clearTimeout(autoSaveTimer);
  autoSaveTimer = setTimeout(() => saveDraftNow(true), 1400);
});

async function runWithCustomInput(overrideStdin = null) {
  if (!activeProblem.value || runningCustom.value) return;
  const inputToRun = overrideStdin !== null ? overrideStdin : effectiveStdin.value;
  lastRunStdin.value = inputToRun;
  consoleCollapsed.value = false;
  runningCustom.value = true;
  customRunResult.value = null;
  activeConsoleTab.value = 'run';
  try {
    const { data } = await api.post(`/contests/${contestId.value}/run`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value,
      stdinData: inputToRun
    });
    customRunResult.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    runningCustom.value = false;
  }
}

function runSampleDirectly(idx, sampleInput) {
  selectedCaseIdx.value = idx;
  runWithCustomInput(sampleInput || '');
}

async function copySampleInput(sampleInput, idx) {
  try {
    await navigator.clipboard.writeText(sampleInput || '');
    copiedSampleIdx.value = idx;
    toast.info(`Đã sao chép Input Ví dụ #${idx + 1}.`);
    setTimeout(() => {
      copiedSampleIdx.value = -1;
    }, 1800);
  } catch {
    selectedCaseIdx.value = -1;
    customUserStdin.value = sampleInput || '';
  }
}

async function submitOfficialSolution() {
  if (!activeProblem.value || submittingOfficial.value || remainingSec.value <= 0) return;
  consoleCollapsed.value = false;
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
      toast.success(
        `Accepted! Bài ${data.summary.problemLabel} vượt qua ${data.summary.passedTestCount}/${data.summary.totalTestCount} bộ test!`
      );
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
    if (leftTab.value === 'standings') {
      loadQuickScoreboard();
    }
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

// Kéo thả thanh chia đôi kiểu LeetCode
function startSplitDrag(axis) {
  draggingAxis.value = axis;
  document.body.style.userSelect = 'none';
  document.body.style.cursor = axis === 'x' ? 'col-resize' : 'row-resize';
}

function handlePointerMove(e) {
  if (!draggingAxis.value) return;
  if (draggingAxis.value === 'x' && workbenchRef.value) {
    const rect = workbenchRef.value.getBoundingClientRect();
    const pct = ((e.clientX - rect.left) / rect.width) * 100;
    leftWidthPct.value = Math.min(68, Math.max(28, pct));
  } else if (draggingAxis.value === 'y' && rightColRef.value) {
    const rect = rightColRef.value.getBoundingClientRect();
    const pct = ((e.clientY - rect.top) / rect.height) * 100;
    editorHeightPct.value = Math.min(82, Math.max(28, pct));
  }
}

function stopSplitDrag() {
  if (!draggingAxis.value) return;
  draggingAxis.value = null;
  document.body.style.userSelect = '';
  document.body.style.cursor = '';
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
  window.addEventListener('mousemove', handlePointerMove);
  window.addEventListener('mouseup', stopSplitDrag);
  tickInterval = setInterval(() => {
    if (remainingSec.value > 0) remainingSec.value -= 1;
  }, 1000);
});

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleGlobalKeydown);
  window.removeEventListener('mousemove', handlePointerMove);
  window.removeEventListener('mouseup', stopSplitDrag);
  if (tickInterval) clearInterval(tickInterval);
  if (autoSaveTimer) clearTimeout(autoSaveTimer);
});
</script>

<template>
  <StudentLayout :ide-mode="true">
    <div v-if="contestDetail" class="lc-shell">
      <!-- Thanh công cụ trên cùng kiểu LeetCode Contest Workspace -->
      <div class="lc-subbar">
        <!-- Cụm trái: Rời phòng + Chuyển bài A/B/C/D -->
        <div class="d-flex align-items-center gap-2" style="min-width: 0; flex: 1 1 auto;">
          <router-link to="/contests" class="btn btn-secondary btn-sm" title="Danh sách kỳ thi">
            ← Phòng thi
          </router-link>

          <div class="d-none d-xl-block" style="max-width: 15rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 700; font-size: 0.85rem; color: var(--text);">
            {{ contestDetail.contest.title }}
          </div>

          <span class="d-none d-xl-inline" style="color: var(--border-strong);">|</span>

          <div class="d-flex align-items-center gap-1" style="min-width: 0;">
            <button
              class="btn btn-secondary btn-sm"
              style="padding: 0 0.48rem;"
              :disabled="activeProblemIndex <= 0"
              title="Bài trước"
              @click="stepProblem(-1)"
            >
              ‹
            </button>

            <div class="lc-prob-pills">
              <button
                v-for="p in contestDetail.problems"
                :key="p.problemId"
                class="lc-prob-pill"
                :class="{
                  active: activeProblem?.problemId === p.problemId,
                  solved: p.solvedByMe
                }"
                :title="`${p.problemLabel}. ${p.title}`"
                @click="selectProblem(p.problemId)"
              >
                <span>Bài {{ p.problemLabel }}</span>
                <span v-if="p.solvedByMe">✓</span>
                <span v-else-if="p.myAttempts > 0" style="opacity: 0.75;">({{ p.myAttempts }})</span>
              </button>
            </div>

            <button
              class="btn btn-secondary btn-sm"
              style="padding: 0 0.48rem;"
              :disabled="activeProblemIndex < 0 || activeProblemIndex >= contestDetail.problems.length - 1"
              title="Bài tiếp theo"
              @click="stepProblem(1)"
            >
              ›
            </button>
          </div>
        </div>

        <!-- Cụm giữa kiểu LeetCode: Run + Submit nổi bật -->
        <div class="lc-run-group">
          <button
            type="button"
            class="lc-btn-run"
            :disabled="runningCustom || !activeProblem"
            title="Biên dịch & chạy thử với Testcase đang chọn (Ctrl + Enter)"
            @click="runWithCustomInput()"
          >
            <svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor">
              <polygon points="5 3 19 12 5 21 5 3" />
            </svg>
            <span>{{ runningCustom ? 'Đang chạy...' : 'Chạy thử' }}</span>
          </button>

          <button
            type="button"
            class="lc-btn-submit"
            :disabled="submittingOfficial || remainingSec <= 0 || !activeProblem"
            title="Nộp bài chấm toàn bộ Test Case ICPC (Ctrl + Shift + Enter)"
            @click="submitOfficialSolution"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3">
              <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" />
              <polyline points="22 4 12 14.01 9 11.01" />
            </svg>
            <span>{{ submittingOfficial ? 'Đang chấm...' : 'Nộp bài ICPC' }}</span>
          </button>
        </div>

        <!-- Cụm phải: Tiến độ + Đồng hồ + Chế độ Tập trung + Bảng xếp hạng -->
        <div class="d-flex align-items-center gap-2">
          <span class="badge verdict-AC d-none d-md-inline-flex">
            ✓ {{ solvedCount }} / {{ contestDetail.problems.length }} bài AC
          </span>

          <span :class="timerClass" title="Thời gian làm bài">
            ⏱ {{ formattedCountdown }}
          </span>

          <button
            type="button"
            class="btn btn-secondary btn-sm"
            :title="focusMode ? 'Hiện lại khung đề bài' : 'Phóng rộng khung Code toàn màn hình'"
            @click="focusMode = !focusMode"
          >
            {{ focusMode ? '◧ Hiện đề bài' : '⛶ Tập trung' }}
          </button>

          <router-link :to="`/contests/${contestId}/scoreboard`" class="btn btn-primary btn-sm">
            🏆 Bảng Xếp Hạng
          </router-link>
        </div>
      </div>

      <!-- Không gian làm việc 2 cột chia đôi có thanh kéo kiểu LeetCode -->
      <div v-if="activeProblem" ref="workbenchRef" class="lc-workbench">
        <!-- CỘT TRÁI: Đề bài / Lịch sử nộp / Xếp hạng nhanh -->
        <section
          v-show="!focusMode"
          class="lc-pane"
          :style="{ width: `${leftWidthPct}%` }"
        >
          <div class="lc-pane-head">
            <div class="lc-tabs">
              <button
                class="lc-tab"
                :class="{ active: leftTab === 'statement' }"
                @click="switchLeftTab('statement')"
              >
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                  <polyline points="14 2 14 8 20 8" />
                </svg>
                Đề bài
              </button>
              <button
                class="lc-tab"
                :class="{ active: leftTab === 'submissions' }"
                @click="switchLeftTab('submissions')"
              >
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <circle cx="12" cy="12" r="10" />
                  <polyline points="12 6 12 12 16 14" />
                </svg>
                Lịch sử nộp ({{ contestSubmissions.length }})
              </button>
              <button
                class="lc-tab"
                :class="{ active: leftTab === 'standings' }"
                @click="switchLeftTab('standings')"
              >
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M18 20V10M12 20V4M6 20v-6" />
                </svg>
                Xếp hạng nhanh
              </button>
            </div>
          </div>

          <!-- Nội dung Tab 1: ĐỀ BÀI CHUẨN LEETCODE -->
          <div v-if="leftTab === 'statement'" class="lc-pane-body lc-statement">
            <div class="d-flex align-items-start justify-content-between gap-2 mb-2">
              <h2 style="margin: 0; font-size: 1.28rem; font-weight: 800; line-height: 1.32; color: var(--text);">
                {{ activeProblem.problemLabel }}. {{ activeProblem.title }}
              </h2>
              <span v-if="activeProblemMeta?.solvedByMe" class="badge verdict-AC">
                ✓ Đã giải (Solved)
              </span>
            </div>

            <!-- Hàng huy hiệu kiểu LeetCode -->
            <div class="d-flex flex-wrap align-items-center gap-2 mb-3 pb-3" style="border-bottom: 1px solid var(--border);">
              <span class="badge" :class="`diff-${activeProblem.difficulty}`">
                {{ diffMap[activeProblem.difficulty] || activeProblem.difficulty }}
              </span>
              <span class="badge badge-ENDED">
                ⏱ Giới hạn: {{ activeProblem.timeLimitMs }} ms
              </span>
              <span class="badge badge-ENDED">
                💾 Bộ nhớ: {{ activeProblem.memoryLimitMb }} MB
              </span>
              <span class="b b-code">
                {{ activeProblem.problemCode }}
              </span>
            </div>

            <!-- Nội dung phát biểu bài toán -->
            <div style="white-space: pre-wrap;">{{ activeProblem.description }}</div>

            <div v-if="activeProblem.inputFormat">
              <div class="lc-section-title">📥 Định dạng dữ liệu vào (Input)</div>
              <div style="white-space: pre-wrap;">{{ activeProblem.inputFormat }}</div>
            </div>

            <div v-if="activeProblem.outputFormat">
              <div class="lc-section-title">📤 Định dạng dữ liệu ra (Output)</div>
              <div style="white-space: pre-wrap;">{{ activeProblem.outputFormat }}</div>
            </div>

            <!-- Các Ví dụ mẫu phong cách LeetCode -->
            <div v-if="sampleCases.length > 0" class="mt-3">
              <div
                v-for="(st, idx) in sampleCases"
                :key="idx"
                class="lc-example"
              >
                <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
                  <strong style="font-size: 0.88rem; color: var(--primary);">
                    Ví dụ {{ idx + 1 }}:
                  </strong>
                  <div class="d-flex gap-1">
                    <button
                      type="button"
                      class="btn btn-secondary btn-sm"
                      @click="copySampleInput(st.stdinData, idx)"
                    >
                      {{ copiedSampleIdx === idx ? '✓ Đã chép' : 'Sao chép Input' }}
                    </button>
                    <button
                      type="button"
                      class="btn btn-primary btn-sm"
                      :disabled="runningCustom"
                      @click="runSampleDirectly(idx, st.stdinData)"
                    >
                      ▶ Chạy Ví dụ {{ idx + 1 }}
                    </button>
                  </div>
                </div>

                <div class="row g-2">
                  <div class="col-12 col-md-6">
                    <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">Input (stdin):</div>
                    <div class="lc-io-block">{{ st.stdinData }}</div>
                  </div>
                  <div class="col-12 col-md-6">
                    <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">Output (stdout):</div>
                    <div class="lc-io-block">{{ st.expectedOutput }}</div>
                  </div>
                </div>

                <div
                  v-if="st.explanation"
                  style="margin-top: 0.55rem; font-size: 0.82rem; color: var(--text-secondary);"
                >
                  <strong>Giải thích:</strong> {{ st.explanation }}
                </div>
              </div>
            </div>

            <!-- Ràng buộc dữ liệu -->
            <div v-if="activeProblem.constraintsText" class="mt-3">
              <div class="lc-section-title">📐 Giới hạn &amp; Ràng buộc</div>
              <div class="lc-io-block">{{ activeProblem.constraintsText }}</div>
            </div>
          </div>

          <!-- Nội dung Tab 2: LỊCH SỬ NỘP BÀI -->
          <div v-else-if="leftTab === 'submissions'" class="lc-pane-body">
            <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
              <strong style="font-size: 0.92rem;">Các lượt nộp của bạn</strong>
              <label class="sw">
                <input v-model="historyOnlyActiveProblem" type="checkbox" />
                <span class="sw__ui" />
                <span>Chỉ bài {{ activeProblem.problemLabel }}</span>
              </label>
            </div>

            <div v-if="displayedSubmissions.length === 0" class="empty-box" style="padding: 2rem 1rem;">
              Chưa có lượt nộp chính thức nào cho phạm vi này.
            </div>
            <div v-else class="tw">
              <table class="table-oj">
                <thead>
                  <tr>
                    <th>#ID</th>
                    <th>Bài</th>
                    <th>Kết quả</th>
                    <th>Bộ test</th>
                    <th>Thời gian</th>
                    <th style="text-align: right;">Khôi phục</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="sub in displayedSubmissions" :key="sub.submissionId">
                    <td><code>#{{ sub.submissionId }}</code></td>
                    <td><strong>{{ sub.problemLabel }}</strong> <small class="text-muted">({{ sub.language }})</small></td>
                    <td>
                      <span class="badge" :class="`verdict-${sub.verdict}`">{{ sub.verdict }}</span>
                    </td>
                    <td><strong>{{ sub.passedTestCount }}</strong>/{{ sub.totalTestCount }}</td>
                    <td style="font-size: 0.8rem;">{{ sub.executionTimeMs }} ms</td>
                    <td style="text-align: right;">
                      <button class="btn btn-secondary btn-sm" @click="restorePastSubmission(sub.submissionId)">
                        ↺ Nạp code
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <!-- Nội dung Tab 3: XẾP HẠNG ICPC NHANH NGAY TRONG PHÒNG CODE -->
          <div v-else-if="leftTab === 'standings'" class="lc-pane-body">
            <div class="d-flex justify-content-between align-items-center mb-3">
              <div>
                <strong style="font-size: 0.95rem;">Bảng Xếp Hạng Trực Tuyến</strong>
                <div style="font-size: 0.77rem; color: var(--text-muted);">
                  Phạt +{{ contestDetail.contest.penaltyMinutes }} phút mỗi lần nộp sai trước khi AC
                </div>
              </div>
              <div class="d-flex gap-1">
                <button class="btn btn-secondary btn-sm" :disabled="loadingQuickBoard" @click="loadQuickScoreboard">
                  ↻ Cập nhật
                </button>
                <router-link :to="`/contests/${contestId}/scoreboard`" class="btn btn-primary btn-sm">
                  Mở rộng
                </router-link>
              </div>
            </div>

            <div v-if="loadingQuickBoard && !quickScoreboard" style="color: var(--text-muted); font-size: 0.86rem;">
              Đang tải bảng xếp hạng...
            </div>
            <div v-else-if="quickScoreboard" class="tw">
              <table class="table-oj">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Thí sinh</th>
                    <th style="text-align: center;">AC</th>
                    <th style="text-align: center;">Penalty</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="row in quickScoreboard.rows"
                    :key="row.studentId"
                    :class="{ 'icpc-row-me': row.studentId === currentUser?.userId }"
                  >
                    <td><strong>#{{ row.rank }}</strong></td>
                    <td>
                      <div style="font-weight: 600; font-size: 0.84rem;">{{ row.studentName }}</div>
                      <code style="font-size: 0.72rem; color: var(--text-muted);">{{ row.studentId }}</code>
                    </td>
                    <td style="text-align: center; font-weight: 800; color: var(--success-strong);">
                      {{ row.solvedCount }}
                    </td>
                    <td style="text-align: center; font-family: var(--font-mono); font-size: 0.82rem;">
                      {{ row.totalPenaltyMinutes }}p
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- Thanh kéo chia cột ngang kiểu LeetCode -->
        <div
          v-show="!focusMode"
          class="lc-splitter-x"
          :class="{ dragging: draggingAxis === 'x' }"
          title="Kéo để thay đổi độ rộng khung đề bài / khung code"
          @mousedown="startSplitDrag('x')"
        />

        <!-- CỘT PHẢI: Trình soạn thảo C/C++ (trên) + Ngăn Testcase/Kết quả (dưới) -->
        <div
          ref="rightColRef"
          class="d-flex flex-column"
          style="flex: 1 1 0%; min-width: 0; min-height: 0;"
        >
          <!-- KHUNG TRÊN: CODEMIRROR 6 C/C++ EDITOR -->
          <section
            class="lc-pane"
            :style="{
              height: consoleCollapsed ? 'calc(100% - 44px)' : `${editorHeightPct}%`,
              flex: consoleCollapsed ? '1 1 auto' : 'none'
            }"
          >
            <div class="lc-pane-head">
              <div class="d-flex align-items-center gap-2 flex-wrap">
                <span style="font-weight: 700; font-size: 0.82rem; color: var(--primary); display: inline-flex; align-items: center; gap: 0.3rem;">
                  <code>&lt;/&gt;</code> Code
                </span>

                <select
                  v-model="language"
                  class="select"
                  style="width: auto; min-height: 1.9rem; padding: 0.15rem 2rem 0.15rem 0.6rem; font-size: 0.8rem; font-weight: 700;"
                  @change="handleLanguageChange"
                >
                  <option v-if="contestDetail.contest.allowCpp" value="CPP">C++17 (g++ -O2)</option>
                  <option v-if="contestDetail.contest.allowC" value="C">C11 (gcc -O2)</option>
                </select>

                <select
                  v-model.number="editorFontSize"
                  class="select"
                  style="width: auto; min-height: 1.9rem; padding: 0.15rem 1.85rem 0.15rem 0.55rem; font-size: 0.78rem;"
                >
                  <option :value="13">13 px</option>
                  <option :value="14">14 px</option>
                  <option :value="15">15 px</option>
                  <option :value="16">16 px</option>
                  <option :value="18">18 px</option>
                </select>
              </div>

              <div class="d-flex align-items-center gap-2">
                <span style="font-size: 0.74rem; color: var(--text-muted);" class="d-none d-sm-inline">
                  <template v-if="savingDraft">● Đang lưu nháp...</template>
                  <template v-else-if="lastSavedTime">✓ Đã lưu {{ lastSavedTime }}</template>
                  <template v-else>Tự động lưu nháp</template>
                </span>

                <button
                  type="button"
                  class="btn btn-secondary btn-sm"
                  style="min-height: 1.85rem; padding: 0 0.55rem;"
                  :title="editorDark ? 'Chuyển sang nền Sáng' : 'Chuyển sang nền Tối'"
                  @click="editorDark = !editorDark"
                >
                  {{ editorDark ? '☀️ Sáng' : '🌙 Tối' }}
                </button>

                <button
                  type="button"
                  class="btn btn-secondary btn-sm"
                  style="min-height: 1.85rem; padding: 0 0.55rem;"
                  title="Khôi phục khung code mẫu ban đầu"
                  @click="resetToStarterCode"
                >
                  ↺ Khung mẫu
                </button>
              </div>
            </div>

            <div style="flex: 1; min-height: 0; overflow: hidden;" :style="{ fontSize: `${editorFontSize}px` }">
              <Codemirror
                v-model="sourceCode"
                :style="{ height: '100%' }"
                :autofocus="true"
                :indent-with-tab="true"
                :tab-size="4"
                :extensions="cmExtensions"
              />
            </div>
          </section>

          <!-- Thanh kéo chia hàng dọc kiểu LeetCode -->
          <div
            v-show="!consoleCollapsed"
            class="lc-splitter-y"
            :class="{ dragging: draggingAxis === 'y' }"
            title="Kéo lên/xuống để thay đổi chiều cao ngăn Testcase"
            @mousedown="startSplitDrag('y')"
          />

          <!-- KHUNG DƯỚI: NGĂN TESTCASE & KẾT QUẢ KIỂU LEETCODE -->
          <section
            class="lc-pane"
            :style="consoleCollapsed ? 'flex: none; height: 42px; margin-top: 6px;' : 'flex: 1 1 0%; min-height: 0;'"
          >
            <div class="lc-pane-head">
              <div class="lc-tabs">
                <button
                  class="lc-tab"
                  :class="{ active: activeConsoleTab === 'testcase' }"
                  @click="consoleCollapsed = false; activeConsoleTab = 'testcase'"
                >
                  ☑ Testcase
                </button>

                <button
                  class="lc-tab"
                  :class="{ active: activeConsoleTab === 'run' }"
                  @click="consoleCollapsed = false; activeConsoleTab = 'run'"
                >
                  ▶ Kết quả Chạy thử
                  <span
                    v-if="customRunDisplayStatus"
                    class="badge"
                    :class="customRunDisplayStatus.badgeClass"
                    style="margin-left: 2px; padding: 0.1rem 0.45rem; font-size: 0.7rem;"
                  >
                    {{ customRunDisplayStatus.shortLabel }}
                  </span>
                </button>

                <button
                  class="lc-tab"
                  :class="{ active: activeConsoleTab === 'verdict' }"
                  @click="consoleCollapsed = false; activeConsoleTab = 'verdict'"
                >
                  🏅 Kết quả Chấm ICPC
                  <span
                    v-if="latestSubmissionDetail"
                    class="badge"
                    :class="`verdict-${latestSubmissionDetail.summary.verdict}`"
                    style="margin-left: 2px; padding: 0.1rem 0.45rem; font-size: 0.7rem;"
                  >
                    {{ latestSubmissionDetail.summary.verdict }}
                  </span>
                </button>
              </div>

              <button
                type="button"
                class="btn btn-secondary btn-sm"
                style="min-height: 1.75rem; padding: 0 0.5rem;"
                @click="consoleCollapsed = !consoleCollapsed"
              >
                {{ consoleCollapsed ? '▴ Mở ngăn kết quả' : '▾ Thu gọn' }}
              </button>
            </div>

            <div v-show="!consoleCollapsed" class="lc-pane-body" style="padding: 0.85rem 1.05rem;">
              <!-- TAB 1: TESTCASE (Các thẻ Case 1 / Case 2 / + Tự nhập chuẩn LeetCode) -->
              <div v-if="activeConsoleTab === 'testcase'">
                <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
                  <div class="lc-case-pills" style="margin-bottom: 0;">
                    <button
                      v-for="(st, idx) in sampleCases"
                      :key="idx"
                      type="button"
                      class="lc-case-pill"
                      :class="{ active: selectedCaseIdx === idx }"
                      @click="selectedCaseIdx = idx"
                    >
                      Case {{ idx + 1 }}
                    </button>
                    <button
                      type="button"
                      class="lc-case-pill"
                      :class="{ active: selectedCaseIdx === -1 }"
                      @click="selectedCaseIdx = -1"
                    >
                      + Input tự nhập
                    </button>
                  </div>

                  <button
                    type="button"
                    class="btn btn-primary btn-sm"
                    :disabled="runningCustom"
                    @click="runWithCustomInput()"
                  >
                    ▶ Chạy {{ selectedCaseIdx >= 0 ? `Case ${selectedCaseIdx + 1}` : 'Input tự nhập' }}
                  </button>
                </div>

                <!-- Chế độ xem Case mẫu -->
                <div v-if="selectedCaseIdx >= 0 && sampleCases[selectedCaseIdx]" class="row g-2">
                  <div class="col-12 col-md-6">
                    <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">
                      stdin =
                    </div>
                    <div class="lc-io-block">{{ sampleCases[selectedCaseIdx].stdinData }}</div>
                  </div>
                  <div class="col-12 col-md-6">
                    <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">
                      Output mẫu mong đợi =
                    </div>
                    <div class="lc-io-block">{{ sampleCases[selectedCaseIdx].expectedOutput }}</div>
                  </div>
                </div>

                <!-- Chế độ Input tự nhập tùy ý -->
                <div v-else>
                  <div style="font-size: 0.78rem; color: var(--text-muted); margin-bottom: 0.35rem;">
                    Nhập dữ liệu <code>stdin</code> bất kỳ để kiểm thử biên (không bị tính phạt ICPC):
                  </div>
                  <textarea
                    v-model="customUserStdin"
                    rows="3"
                    class="textarea mono"
                    placeholder="Nhập dữ liệu stdin tùy chỉnh tại đây..."
                  />
                </div>
              </div>

              <!-- TAB 2: KẾT QUẢ CHẠY THỬ (TEST RESULT PHONG CÁCH LEETCODE) -->
              <div v-else-if="activeConsoleTab === 'run'">
                <div v-if="runningCustom" class="d-flex align-items-center gap-2 py-2" style="color: var(--primary); font-weight: 600;">
                  <span class="spinner-border spinner-border-sm" role="status" />
                  <span>Đang biên dịch bằng <code>{{ language === 'C' ? 'gcc -std=c11 -O2' : 'g++ -std=c++17 -O2' }}</code> và chạy thử...</span>
                </div>

                <div v-else-if="!customRunResult" style="padding: 0.75rem 0; color: var(--text-muted); font-size: 0.86rem;">
                  Nhấn <strong>"Chạy thử"</strong> trên thanh công cụ (hoặc <kbd>Ctrl</kbd> + <kbd>Enter</kbd>) để kiểm tra kết quả chương trình trước khi nộp.
                </div>

                <div v-else>
                  <!-- Thanh tiêu đề kết quả trực quan như LeetCode -->
                  <div
                    class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-2 p-2"
                    style="border-radius: 8px; border: 1px solid var(--border);"
                    :style="{
                      background:
                        customRunDisplayStatus?.tone === 'success'
                          ? 'var(--success-soft)'
                          : customRunDisplayStatus?.tone === 'danger'
                            ? 'var(--danger-soft)'
                            : 'var(--primary-soft)'
                    }"
                  >
                    <strong
                      style="font-size: 0.94rem;"
                      :style="{
                        color:
                          customRunDisplayStatus?.tone === 'success'
                            ? 'var(--success-strong)'
                            : customRunDisplayStatus?.tone === 'danger'
                              ? 'var(--danger-strong)'
                              : 'var(--primary)'
                      }"
                    >
                      {{ customRunDisplayStatus?.label }}
                    </strong>
                    <span class="badge badge-ENDED">
                      Runtime: {{ customRunResult.executionTimeMs }} ms
                    </span>
                  </div>

                  <div v-if="customRunResult.compileMessage">
                    <div style="font-size: 0.78rem; font-weight: 700; color: var(--danger-strong);">
                      Thông báo trình biên dịch (Compiler Output):
                    </div>
                    <div class="lc-io-block" style="background: var(--danger-soft); border-color: var(--danger-border); color: var(--danger-strong);">
                      {{ customRunResult.compileMessage }}
                    </div>
                  </div>

                  <div v-else class="row g-2">
                    <div class="col-12" :class="customRunDisplayStatus?.expectedSample ? 'col-md-4' : 'col-md-6'">
                      <div style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">Input đã chạy:</div>
                      <div class="lc-io-block">{{ lastRunStdin || '(Trống)' }}</div>
                    </div>
                    <div class="col-12" :class="customRunDisplayStatus?.expectedSample ? 'col-md-4' : 'col-md-6'">
                      <div style="font-size: 0.76rem; font-weight: 700; color: var(--text);">Output thực tế (stdout):</div>
                      <div class="lc-io-block">{{ customRunResult.stdout || '(Chương trình không in ra dữ liệu nào trên stdout)' }}</div>
                    </div>
                    <div v-if="customRunDisplayStatus?.expectedSample" class="col-12 col-md-4">
                      <div style="font-size: 0.76rem; font-weight: 700; color: var(--success-strong);">Output mẫu mong đợi:</div>
                      <div class="lc-io-block">{{ customRunDisplayStatus.expectedSample }}</div>
                    </div>
                    <div v-if="customRunResult.stderr" class="col-12">
                      <div style="font-size: 0.76rem; font-weight: 700; color: var(--warning-strong);">Luồng lỗi chuẩn (stderr):</div>
                      <div class="lc-io-block">{{ customRunResult.stderr }}</div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- TAB 3: KẾT QUẢ CHẤM CHÍNH THỨC PURE ICPC -->
              <div v-else-if="activeConsoleTab === 'verdict'">
                <div v-if="submittingOfficial" class="d-flex align-items-center gap-2 py-2" style="color: var(--success-strong); font-weight: 600;">
                  <span class="spinner-border spinner-border-sm" role="status" />
                  <span>Máy chấm ICPC đang biên dịch &amp; thực thi toàn bộ Sample + Hidden Test Cases...</span>
                </div>

                <div v-else-if="!latestSubmissionDetail" style="padding: 0.75rem 0; color: var(--text-muted); font-size: 0.86rem;">
                  Chưa có lượt nộp chính thức mới trong phiên này. Khi đã kiểm tra kỹ, nhấn <strong>"Nộp bài ICPC"</strong> (<kbd>Ctrl</kbd>+<kbd>Shift</kbd>+<kbd>Enter</kbd>).
                </div>

                <div v-else>
                  <!-- Banner Verdict + Bootstrap Progress Bar -->
                  <div
                    class="p-3 mb-2"
                    style="border-radius: 10px; border: 1px solid var(--border);"
                    :style="{
                      background:
                        latestSubmissionDetail.summary.verdict === 'AC'
                          ? 'var(--success-soft)'
                          : 'var(--danger-soft)'
                    }"
                  >
                    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
                      <div class="d-flex align-items-center gap-2">
                        <span class="badge" :class="`verdict-${latestSubmissionDetail.summary.verdict}`" style="font-size: 0.88rem; padding: 0.3rem 0.75rem;">
                          {{ latestSubmissionDetail.summary.verdict }}
                        </span>
                        <strong style="font-size: 0.96rem;">
                          <template v-if="latestSubmissionDetail.summary.verdict === 'AC'">
                            Accepted — Hoàn thành trọn vẹn 100% bộ kiểm thử!
                          </template>
                          <template v-else>
                            Vượt qua {{ latestSubmissionDetail.summary.passedTestCount }} / {{ latestSubmissionDetail.summary.totalTestCount }} bộ kiểm thử (Chưa tính Solved theo chuẩn Pure ICPC)
                          </template>
                        </strong>
                      </div>
                      <div class="d-flex gap-2" style="font-size: 0.8rem; font-weight: 700;">
                        <span class="badge badge-ENDED">⏱ {{ latestSubmissionDetail.summary.executionTimeMs }} ms</span>
                        <span class="badge badge-ENDED">💾 {{ latestSubmissionDetail.summary.memoryKb }} KB</span>
                      </div>
                    </div>

                    <div class="progress" style="height: 8px; background: rgba(255,255,255,0.7);">
                      <div
                        class="progress-bar"
                        role="progressbar"
                        :style="{
                          width: `${passPercent}%`,
                          backgroundColor:
                            latestSubmissionDetail.summary.verdict === 'AC'
                              ? 'var(--success-strong)'
                              : 'var(--danger-strong)'
                        }"
                      />
                    </div>
                  </div>

                  <div v-if="latestSubmissionDetail.compileMessage" class="mb-2">
                    <div style="font-size: 0.78rem; font-weight: 700; color: var(--danger-strong);">Lỗi biên dịch:</div>
                    <div class="lc-io-block" style="background: var(--danger-soft); color: var(--danger-strong);">
                      {{ latestSubmissionDetail.compileMessage }}
                    </div>
                  </div>

                  <!-- Lưới từng Test Case trực quan -->
                  <div v-if="latestSubmissionDetail.testResults?.length" class="d-flex flex-wrap gap-2 mt-2">
                    <div
                      v-for="tr in latestSubmissionDetail.testResults"
                      :key="tr.orderIndex"
                      class="d-inline-flex align-items-center gap-1 px-2 py-1"
                      style="border-radius: 7px; border: 1px solid var(--border); background: var(--surface); font-size: 0.77rem;"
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
          </section>
        </div>
      </div>
    </div>
  </StudentLayout>
</template>
