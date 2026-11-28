<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Codemirror } from 'vue-codemirror';
import { cpp } from '@codemirror/lang-cpp';
import { oneDark } from '@codemirror/theme-one-dark';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';

const route = useRoute();
const router = useRouter();
const contestId = computed(() => Number(route.params.contestId));

const cmExtensions = [cpp(), oneDark];

const contestDetail = ref(null);
const activeProblem = ref(null);
const language = ref('CPP');
const sourceCode = ref('');
const customStdin = ref('');

const draftsMap = ref({});
const contestSubmissions = ref([]);

const runningCustom = ref(false);
const submittingOfficial = ref(false);
const savingDraft = ref(false);

const customRunResult = ref(null);
const latestSubmissionDetail = ref(null);
const errorMsg = ref('');
const statusToast = ref('');

const remainingSec = ref(0);
let tickInterval = null;

const formattedCountdown = computed(() => {
  const s = Math.max(0, remainingSec.value);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = s % 60;
  const pad = (n) => String(n).padStart(2, '0');
  return `${pad(h)}:${pad(m)}:${pad(sec)}`;
});

async function initializeArena() {
  errorMsg.value = '';
  try {
    const [detailRes, draftsRes, subsRes] = await Promise.all([
      api.get(`/contests/${contestId.value}`),
      api.get(`/contests/${contestId.value}/drafts`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    contestDetail.value = detailRes.data;
    remainingSec.value = detailRes.data.contest.remainingSeconds || 0;

    if (!detailRes.data.contest.joined && detailRes.data.contest.passwordProtected) {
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
    errorMsg.value = extractErrorMessage(err);
  }
}

async function selectProblem(problemId) {
  errorMsg.value = '';
  customRunResult.value = null;
  latestSubmissionDetail.value = null;
  try {
    const { data } = await api.get(`/contests/${contestId.value}/problems/${problemId}`);
    activeProblem.value = data;
    customStdin.value = data.sampleTestCases?.[0]?.stdinData || '';
    loadEditorBuffer();
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

function loadEditorBuffer() {
  if (!activeProblem.value) return;
  const key = `${activeProblem.value.problemId}_${language.value}`;
  if (draftsMap.value[key]) {
    sourceCode.value = draftsMap.value[key];
    return;
  }
  sourceCode.value =
    language.value === 'C'
      ? activeProblem.value.starterCodeC || '#include <stdio.h>\n\nint main(void) {\n    return 0;\n}\n'
      : activeProblem.value.starterCodeCpp || '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    return 0;\n}\n';
}

function handleLanguageChange() {
  loadEditorBuffer();
}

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
    if (showNotice) {
      statusToast.value = 'Đã lưu bản nháp lên máy chủ.';
      setTimeout(() => { statusToast.value = ''; }, 2500);
    }
  } catch {
    // Không chặn luồng làm bài nếu lưu nháp thất bại tạm thời
  } finally {
    savingDraft.value = false;
  }
}

async function runWithCustomInput() {
  if (!activeProblem.value) return;
  runningCustom.value = true;
  errorMsg.value = '';
  customRunResult.value = null;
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
    errorMsg.value = extractErrorMessage(err);
  } finally {
    runningCustom.value = false;
  }
}

async function submitOfficialSolution() {
  if (!activeProblem.value) return;
  submittingOfficial.value = true;
  errorMsg.value = '';
  customRunResult.value = null;
  try {
    const { data } = await api.post(`/contests/${contestId.value}/submissions`, {
      problemId: activeProblem.value.problemId,
      language: language.value,
      sourceCode: sourceCode.value
    });
    latestSubmissionDetail.value = data;
    const [detailRes, subsRes] = await Promise.all([
      api.get(`/contests/${contestId.value}`),
      api.get(`/contests/${contestId.value}/submissions`)
    ]);
    contestDetail.value = detailRes.data;
    contestSubmissions.value = subsRes.data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    submittingOfficial.value = false;
  }
}

function copySampleToCustom(sampleInput) {
  customStdin.value = sampleInput;
}

onMounted(() => {
  initializeArena();
  tickInterval = setInterval(() => {
    if (remainingSec.value > 0) {
      remainingSec.value -= 1;
    }
  }, 1000);
});

onBeforeUnmount(() => {
  if (tickInterval) clearInterval(tickInterval);
});
</script>

<template>
  <StudentLayout>
    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>
    <div v-if="statusToast" class="alert-success">{{ statusToast }}</div>

    <div v-if="contestDetail" class="card" style="padding: 0.9rem 1.2rem;">
      <div style="display: flex; justify-content: space-between; align-items: center; gap: 1rem; flex-wrap: wrap;">
        <div>
          <div style="font-weight: 700; font-size: 1.08rem;">{{ contestDetail.contest.title }}</div>
          <div style="font-size: 0.8rem; color: var(--text-muted);">
            Chế độ ICPC thuần: chỉ tính Solved khi đạt <code>AC</code> trên 100% test • Phạt +{{ contestDetail.contest.penaltyMinutes }} phút cho mỗi lần nộp sai trước AC
          </div>
        </div>

        <div style="display: flex; align-items: center; gap: 0.75rem;">
          <span class="timer-badge">⏱ {{ formattedCountdown }}</span>
          <router-link :to="`/contests/${contestId}/scoreboard`" class="btn btn-secondary btn-sm">
            Bảng Xếp Hạng ICPC
          </router-link>
        </div>
      </div>

      <div class="problem-tabs" style="margin-top: 0.85rem;">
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
          Bài {{ p.problemLabel }}: {{ p.title }}
          <span v-if="p.solvedByMe"> ✓</span>
        </button>
      </div>
    </div>

    <div v-if="activeProblem" class="arena-split">
      <!-- Cột trái: Đề bài & Sample Test -->
      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
          <h2 style="margin: 0; font-size: 1.25rem;">
            {{ activeProblem.problemLabel }}. {{ activeProblem.title }}
          </h2>
          <span class="badge" :class="`badge-${activeProblem.difficulty}`">{{ activeProblem.difficulty }}</span>
        </div>

        <div style="font-size: 0.83rem; color: var(--text-muted); margin-bottom: 1rem;">
          Giới hạn thời gian: <strong>{{ activeProblem.timeLimitMs }} ms</strong> •
          Giới hạn bộ nhớ: <strong>{{ activeProblem.memoryLimitMb }} MB</strong> •
          Đầu vào chuẩn: <code>stdin</code> • Đầu ra chuẩn: <code>stdout</code>
        </div>

        <div style="white-space: pre-line; margin-bottom: 1rem;">{{ activeProblem.description }}</div>

        <h4 style="margin: 0.8rem 0 0.3rem;">Định dạng dữ liệu vào (Input)</h4>
        <div style="white-space: pre-line; font-size: 0.92rem;">{{ activeProblem.inputFormat }}</div>

        <h4 style="margin: 0.8rem 0 0.3rem;">Định dạng dữ liệu ra (Output)</h4>
        <div style="white-space: pre-line; font-size: 0.92rem;">{{ activeProblem.outputFormat }}</div>

        <template v-if="activeProblem.constraintsInfo">
          <h4 style="margin: 0.8rem 0 0.3rem;">Ràng buộc (Constraints)</h4>
          <div class="sample-box">{{ activeProblem.constraintsInfo }}</div>
        </template>

        <div v-for="(st, idx) in activeProblem.sampleTestCases" :key="idx" style="margin-top: 1rem;">
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <strong>Ví dụ mẫu #{{ idx + 1 }}</strong>
            <button class="btn btn-secondary btn-sm" @click="copySampleToCustom(st.stdinData)">
              Nạp vào ô Chạy thử
            </button>
          </div>
          <div style="font-size: 0.8rem; font-weight: 600; margin-top: 0.3rem;">Sample Input</div>
          <div class="sample-box">{{ st.stdinData || '(Trống)' }}</div>
          <div style="font-size: 0.8rem; font-weight: 600;">Sample Output</div>
          <div class="sample-box">{{ st.expectedOutput }}</div>
          <div v-if="st.explanation" style="font-size: 0.85rem; color: var(--text-muted);">
            <em>Giải thích:</em> {{ st.explanation }}
          </div>
        </div>
      </div>

      <!-- Cột phải: CodeMirror C/C++ Editor + Custom Run + Official Submit -->
      <div>
        <div class="card">
          <div style="display: flex; justify-content: space-between; align-items: center; gap: 0.6rem; margin-bottom: 0.75rem; flex-wrap: wrap;">
            <div style="display: flex; align-items: center; gap: 0.5rem;">
              <label style="font-weight: 600; font-size: 0.86rem;">Ngôn ngữ:</label>
              <select v-model="language" class="select" style="width: 190px;" @change="handleLanguageChange">
                <option v-if="contestDetail?.contest.allowCpp" value="CPP">C++17 (g++ -O2)</option>
                <option v-if="contestDetail?.contest.allowC" value="C">C11 (gcc -O2 -lm)</option>
              </select>
            </div>

            <div style="display: flex; gap: 0.5rem;">
              <button class="btn btn-secondary btn-sm" :disabled="savingDraft" @click="saveDraftQuietly(true)">
                Lưu nháp
              </button>
              <button class="btn btn-secondary btn-sm" :disabled="runningCustom" @click="runWithCustomInput">
                {{ runningCustom ? 'Đang chạy thử...' : '▶ Chạy thử (Không phạt)' }}
              </button>
              <button class="btn btn-success btn-sm" :disabled="submittingOfficial || remainingSec <= 0" @click="submitOfficialSolution">
                {{ submittingOfficial ? 'Đang chấm ICPC...' : 'Nộp Bài Chính Thức' }}
              </button>
            </div>
          </div>

          <Codemirror
            v-model="sourceCode"
            :style="{ height: '380px', borderRadius: '8px', overflow: 'hidden' }"
            :autofocus="true"
            :indent-with-tab="true"
            :tab-size="4"
            :extensions="cmExtensions"
          />

          <div style="margin-top: 0.85rem;">
            <label style="display: block; font-size: 0.83rem; font-weight: 600; margin-bottom: 0.3rem;">
              Dữ liệu vào tùy chỉnh (Custom stdin — dùng cho nút Chạy thử):
            </label>
            <textarea v-model="customStdin" rows="3" class="textarea mono" placeholder="Nhập dữ liệu stdin để kiểm tra trước khi nộp..." />
          </div>
        </div>

        <!-- Kết quả Chạy thử Custom Input -->
        <div v-if="customRunResult" class="card">
          <h4 style="margin-top: 0; margin-bottom: 0.5rem;">
            Kết quả Chạy thử:
            <span class="badge" :class="`verdict-${customRunResult.verdict === 'OK' ? 'AC' : customRunResult.verdict}`">
              {{ customRunResult.verdict }}
            </span>
            <span style="font-size: 0.82rem; font-weight: 400; color: var(--text-muted); margin-left: 0.5rem;">
              ({{ customRunResult.executionTimeMs }} ms)
            </span>
          </h4>
          <div v-if="customRunResult.compileMessage">
            <div style="font-size: 0.82rem; font-weight: 600;">Thông báo trình biên dịch:</div>
            <div class="sample-box">{{ customRunResult.compileMessage }}</div>
          </div>
          <div v-else>
            <div style="font-size: 0.82rem; font-weight: 600;">Stdout thu được:</div>
            <div class="sample-box">{{ customRunResult.stdout || '(Không có dữ liệu in ra stdout)' }}</div>
            <div v-if="customRunResult.stderr" style="font-size: 0.82rem; font-weight: 600;">Stderr:</div>
            <div v-if="customRunResult.stderr" class="sample-box">{{ customRunResult.stderr }}</div>
          </div>
        </div>

        <!-- Kết quả Chấm Chính Thức ICPC -->
        <div v-if="latestSubmissionDetail" class="card">
          <h4 style="margin-top: 0; margin-bottom: 0.5rem;">
            Kết quả Nộp bài #{{ latestSubmissionDetail.summary.submissionId }}:
            <span class="badge" :class="`verdict-${latestSubmissionDetail.summary.verdict}`">
              {{ latestSubmissionDetail.summary.verdict }} — {{ latestSubmissionDetail.summary.verdictDescription }}
            </span>
          </h4>
          <div style="font-size: 0.88rem; margin-bottom: 0.6rem;">
            Vượt qua <strong>{{ latestSubmissionDetail.summary.passedTestCount }} / {{ latestSubmissionDetail.summary.totalTestCount }}</strong> bộ kiểm thử •
            Thời gian chạy lớn nhất: <strong>{{ latestSubmissionDetail.summary.executionTimeMs }} ms</strong>
          </div>
          <div v-if="latestSubmissionDetail.compileMessage" class="sample-box">
            {{ latestSubmissionDetail.compileMessage }}
          </div>
        </div>

        <!-- Lịch sử bài nộp của tôi trong Contest này -->
        <div class="card">
          <h4 style="margin-top: 0; margin-bottom: 0.6rem;">Lịch Sử Nộp Bài Trong Phòng Thi ({{ contestSubmissions.length }})</h4>
          <table class="table">
            <thead>
              <tr>
                <th>#</th>
                <th>Bài</th>
                <th>Ngôn ngữ</th>
                <th>Verdict</th>
                <th>Test</th>
                <th>Time</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="s in contestSubmissions.slice(0, 8)" :key="s.submissionId">
                <td>#{{ s.submissionId }}</td>
                <td><strong>{{ s.problemLabel }}</strong></td>
                <td><code>{{ s.language }}</code></td>
                <td><span class="badge" :class="`verdict-${s.verdict}`">{{ s.verdict }}</span></td>
                <td>{{ s.passedTestCount }}/{{ s.totalTestCount }}</td>
                <td>{{ s.executionTimeMs }} ms</td>
              </tr>
              <tr v-if="contestSubmissions.length === 0">
                <td colspan="6" style="text-align: center; color: var(--text-muted);">Bạn chưa nộp bài nào trong kỳ thi này.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </StudentLayout>
</template>
