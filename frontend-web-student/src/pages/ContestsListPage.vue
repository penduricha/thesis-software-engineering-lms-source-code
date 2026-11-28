<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import StudentLayout from '@/components/StudentLayout.vue';
import api, { extractErrorMessage } from '@/services/api';

const router = useRouter();
const contests = ref([]);
const loading = ref(false);
const errorMsg = ref('');

const passwordTarget = ref(null);
const accessPassword = ref('');
const joining = ref(false);

async function loadContests() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const { data } = await api.get('/contests');
    contests.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    loading.value = false;
  }
}

async function enterContest(contest) {
  errorMsg.value = '';
  if (contest.joined) {
    router.push(`/contests/${contest.contestId}/arena`);
    return;
  }
  if (contest.passwordProtected) {
    passwordTarget.value = contest;
    accessPassword.value = '';
    return;
  }
  await joinContestRequest(contest.contestId, '');
}

async function joinContestRequest(contestId, pwd) {
  joining.value = true;
  errorMsg.value = '';
  try {
    await api.post(`/contests/${contestId}/join`, { accessPassword: pwd });
    passwordTarget.value = null;
    router.push(`/contests/${contestId}/arena`);
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    joining.value = false;
  }
}

onMounted(loadContests);
</script>

<template>
  <StudentLayout>
    <div style="margin-bottom: 1.25rem;">
      <h1 style="margin: 0 0 0.25rem;">Kỳ Thi & Phòng Luyện Tập Lập Trình C/C++</h1>
      <div style="color: var(--text-muted); font-size: 0.92rem;">
        Chấm tự động bằng trình biên dịch <code>gcc -std=c11</code> & <code>g++ -std=c++17</code> theo quy tắc ICPC thuần (AC 100% test cases)
      </div>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div v-if="loading" class="card">Đang tải danh sách kỳ thi của lớp bạn...</div>

    <div v-else>
      <div v-for="c in contests" :key="c.contestId" class="card">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; flex-wrap: wrap;">
          <div>
            <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.35rem;">
              <span class="badge" :class="`badge-${c.status}`">{{ c.status }}</span>
              <span style="font-size: 0.84rem; color: var(--text-muted);">
                {{ c.courseName }} ({{ c.className }})
              </span>
              <span v-if="c.passwordProtected && !c.joined" class="badge badge-MEDIUM">Yêu cầu mật khẩu phòng</span>
            </div>
            <h3 style="margin: 0.2rem 0 0.4rem;">{{ c.title }}</h3>
            <div style="font-size: 0.86rem; color: var(--text-muted);">
              Thời gian mở: {{ c.startTime.replace('T', ' ') }} → {{ c.endTime.replace('T', ' ') }} •
              Thời lượng: <strong>{{ c.durationMinutes }} phút</strong> •
              Số bài: <strong>{{ c.problemCount }} bài</strong> •
              Phạt sai: <strong>+{{ c.penaltyMinutes }} phút</strong>
            </div>
          </div>

          <div style="display: flex; gap: 0.6rem; align-items: center;">
            <router-link :to="`/contests/${c.contestId}/scoreboard`" class="btn btn-secondary">
              Bảng Xếp Hạng ICPC
            </router-link>
            <button
              class="btn btn-primary"
              :disabled="c.status !== 'RUNNING'"
              @click="enterContest(c)"
            >
              {{ c.joined ? 'Tiếp Tục Làm Bài' : 'Vào Phòng Thi' }}
            </button>
          </div>
        </div>
      </div>

      <div v-if="contests.length === 0" class="card" style="text-align: center; color: var(--text-muted);">
        Lớp học phần của bạn hiện chưa có kỳ thi hoặc buổi luyện tập nào.
      </div>
    </div>

    <div v-if="passwordTarget" class="modal-backdrop" @click.self="passwordTarget = null">
      <div class="modal-panel" style="max-width: 420px;">
        <h3 style="margin-top: 0;">Nhập mật khẩu vào phòng thi</h3>
        <p style="font-size: 0.9rem; color: var(--text-muted); margin-top: 0;">
          Kỳ thi: <strong>{{ passwordTarget.title }}</strong>
        </p>
        <form @submit.prevent="joinContestRequest(passwordTarget.contestId, accessPassword)">
          <div style="margin-bottom: 1rem;">
            <input
              v-model="accessPassword"
              type="password"
              class="input"
              placeholder="Nhập mật khẩu do giảng viên cung cấp (VD: ICPC2026)"
              required
            />
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="passwordTarget = null">Hủy</button>
            <button type="submit" class="btn btn-primary" :disabled="joining">
              {{ joining ? 'Đang kiểm tra...' : 'Xác nhận vào thi' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </StudentLayout>
</template>
