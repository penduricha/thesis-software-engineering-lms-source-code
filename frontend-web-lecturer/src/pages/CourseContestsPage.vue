<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { CONTEST_TYPES } from '@/constants/ojConstants';

const route = useRoute();
const courseId = computed(() => Number(route.params.courseId));

const courseInfo = ref(null);
const contests = ref([]);
const bankProblems = ref([]);
const showModal = ref(false);
const editingId = ref(null);
const errorMsg = ref('');

const form = ref(defaultForm());

function defaultForm() {
  const now = new Date();
  const end = new Date(now.getTime() + 7 * 24 * 3600 * 1000);
  return {
    title: '',
    contestType: 'CONTEST',
    startTime: toLocalInput(now),
    endTime: toLocalInput(end),
    durationMinutes: 120,
    accessPassword: '',
    clearPassword: false,
    penaltyMinutes: 20,
    allowC: true,
    allowCpp: true,
    selectedProblemIds: []
  };
}

function toLocalInput(dateObj) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${dateObj.getFullYear()}-${pad(dateObj.getMonth() + 1)}-${pad(dateObj.getDate())}T${pad(dateObj.getHours())}:${pad(dateObj.getMinutes())}`;
}

async function loadData() {
  errorMsg.value = '';
  try {
    const [courseRes, contestsRes, problemsRes] = await Promise.all([
      api.get(`/courses/${courseId.value}`),
      api.get('/contests', { params: { courseId: courseId.value } }),
      api.get('/problems')
    ]);
    courseInfo.value = courseRes.data.course;
    contests.value = contestsRes.data;
    bankProblems.value = problemsRes.data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

function openCreate() {
  editingId.value = null;
  form.value = defaultForm();
  showModal.value = true;
}

async function openEdit(contest) {
  try {
    const { data } = await api.get(`/contests/${contest.contestId}`);
    editingId.value = contest.contestId;
    form.value = {
      title: data.contest.title,
      contestType: data.contest.contestType,
      startTime: data.contest.startTime.slice(0, 16),
      endTime: data.contest.endTime.slice(0, 16),
      durationMinutes: data.contest.durationMinutes,
      accessPassword: '',
      clearPassword: false,
      penaltyMinutes: data.contest.penaltyMinutes,
      allowC: data.contest.allowC,
      allowCpp: data.contest.allowCpp,
      selectedProblemIds: data.problems.map((p) => p.problemId)
    };
    showModal.value = true;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

function indexToLabel(idx) {
  return String.fromCharCode(65 + idx);
}

async function saveContest() {
  errorMsg.value = '';
  if (form.value.selectedProblemIds.length === 0) {
    errorMsg.value = 'Vui lòng chọn ít nhất 1 bài tập cho kỳ thi.';
    return;
  }
  const payload = {
    courseId: courseId.value,
    title: form.value.title,
    contestType: form.value.contestType,
    startTime: form.value.startTime.length === 16 ? `${form.value.startTime}:00` : form.value.startTime,
    endTime: form.value.endTime.length === 16 ? `${form.value.endTime}:00` : form.value.endTime,
    durationMinutes: form.value.durationMinutes,
    accessPassword: form.value.accessPassword,
    clearPassword: form.value.clearPassword,
    penaltyMinutes: form.value.penaltyMinutes,
    allowC: form.value.allowC,
    allowCpp: form.value.allowCpp,
    problems: form.value.selectedProblemIds.map((pid, idx) => ({
      problemId: pid,
      problemLabel: indexToLabel(idx),
      orderIndex: idx + 1
    }))
  };

  try {
    if (editingId.value) {
      await api.put(`/contests/${editingId.value}`, payload);
    } else {
      await api.post('/contests', payload);
    }
    showModal.value = false;
    await loadData();
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

async function removeContest(c) {
  if (!window.confirm(`Xác nhận xóa kỳ thi "${c.title}"? Toàn bộ lịch sử bài nộp trong kỳ thi này sẽ bị xóa.`)) {
    return;
  }
  try {
    await api.delete(`/contests/${c.contestId}`);
    await loadData();
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

onMounted(loadData);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>Kỳ Thi & Luyện Tập ICPC — {{ courseInfo?.courseName || '...' }}</h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Lớp: <strong>{{ courseInfo?.className }}</strong> ({{ courseInfo?.courseCode }})
        </div>
      </div>
      <div style="display: flex; gap: 0.6rem;">
        <router-link to="/courses" class="btn btn-secondary">← Danh sách lớp</router-link>
        <button class="btn btn-primary" @click="openCreate">+ Tạo Contest ICPC Mới</button>
      </div>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div class="card">
      <table class="table">
        <thead>
          <tr>
            <th>Tên Kỳ Thi / Contest</th>
            <th>Loại</th>
            <th>Trạng thái</th>
            <th>Thời lượng / Penalty</th>
            <th>Ngôn ngữ</th>
            <th>Số bài / Thí sinh</th>
            <th>Thao tác</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in contests" :key="c.contestId">
            <td>
              <strong>{{ c.title }}</strong>
              <span v-if="c.passwordProtected" style="margin-left: 0.4rem; font-size: 0.78rem; color: var(--warning);">
                [Có mật khẩu]
              </span>
              <div style="font-size: 0.78rem; color: var(--text-muted);">
                {{ c.startTime.replace('T', ' ') }} → {{ c.endTime.replace('T', ' ') }}
              </div>
            </td>
            <td>{{ c.contestType }}</td>
            <td><span class="badge" :class="`badge-${c.status}`">{{ c.status }}</span></td>
            <td>{{ c.durationMinutes }} phút / +{{ c.penaltyMinutes }}p</td>
            <td>
              <span v-if="c.allowC" class="badge badge-ENDED" style="margin-right: 4px;">C11</span>
              <span v-if="c.allowCpp" class="badge badge-ENDED">C++17</span>
            </td>
            <td>{{ c.problemCount }} bài • {{ c.participantCount }} SV</td>
            <td style="display: flex; gap: 0.45rem;">
              <router-link :to="`/contests/${c.contestId}/monitor`" class="btn btn-primary btn-sm">
                Bảng Xếp Hạng & Bài Nộp
              </router-link>
              <button class="btn btn-secondary btn-sm" @click="openEdit(c)">Sửa</button>
              <button class="btn btn-danger btn-sm" @click="removeContest(c)">Xóa</button>
            </td>
          </tr>
          <tr v-if="contests.length === 0">
            <td colspan="7" style="text-align: center; color: var(--text-muted);">Chưa có kỳ thi nào cho lớp học phần này.</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showModal" class="modal-backdrop" @click.self="showModal = false">
      <div class="modal-panel">
        <h3 style="margin-top: 0;">{{ editingId ? 'Cập Nhật Contest ICPC' : 'Tạo Contest ICPC Mới' }}</h3>
        <form @submit.prevent="saveContest">
          <div class="grid-2">
            <div class="form-group">
              <label>Tiêu đề kỳ thi</label>
              <input v-model="form.title" class="input" placeholder="VD: Thi Thực Hành Giữa Kỳ C/C++" required />
            </div>
            <div class="form-group">
              <label>Hình thức</label>
              <select v-model="form.contestType" class="select">
                <option v-for="t in CONTEST_TYPES" :key="t.value" :value="t.value">{{ t.label }}</option>
              </select>
            </div>
          </div>

          <div class="grid-2">
            <div class="form-group">
              <label>Thời điểm mở phòng</label>
              <input v-model="form.startTime" type="datetime-local" class="input" required />
            </div>
            <div class="form-group">
              <label>Thời điểm đóng phòng</label>
              <input v-model="form.endTime" type="datetime-local" class="input" required />
            </div>
          </div>

          <div class="grid-3">
            <div class="form-group">
              <label>Thời lượng làm bài (phút)</label>
              <input v-model.number="form.durationMinutes" type="number" min="10" max="1440" class="input" required />
            </div>
            <div class="form-group">
              <label>Phạt nộp sai ICPC (phút)</label>
              <input v-model.number="form.penaltyMinutes" type="number" min="0" max="120" class="input" required />
            </div>
            <div class="form-group">
              <label>Mật khẩu phòng thi (để trống nếu mở tự do)</label>
              <input v-model="form.accessPassword" class="input" placeholder="Nhập mật khẩu mới nếu muốn đặt..." />
            </div>
          </div>

          <div style="display: flex; gap: 1.5rem; margin-bottom: 1rem;">
            <label><input v-model="form.allowC" type="checkbox" /> Cho phép C11 (gcc)</label>
            <label><input v-model="form.allowCpp" type="checkbox" /> Cho phép C++17 (g++)</label>
            <label v-if="editingId"><input v-model="form.clearPassword" type="checkbox" /> Gỡ bỏ mật khẩu phòng thi hiện tại</label>
          </div>

          <div class="form-group">
            <label>Chọn danh sách bài tập từ Ngân hàng (Tự động gán nhãn A, B, C... theo thứ tự chọn)</label>
            <div style="max-height: 220px; overflow-y: auto; border: 1px solid var(--border); border-radius: 8px; padding: 0.6rem;">
              <label
                v-for="p in bankProblems"
                :key="p.problemId"
                style="display: flex; align-items: center; gap: 0.6rem; padding: 0.35rem 0.4rem; border-bottom: 1px solid #f1f5f9; cursor: pointer;"
              >
                <input v-model="form.selectedProblemIds" type="checkbox" :value="p.problemId" />
                <code>{{ p.problemCode }}</code>
                <span>{{ p.title }}</span>
                <span style="margin-left: auto; font-size: 0.78rem; color: var(--text-muted);">
                  {{ p.subjectDisplayName }} • {{ p.difficulty }}
                </span>
              </label>
            </div>
          </div>

          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showModal = false">Hủy</button>
            <button type="submit" class="btn btn-primary">Lưu Contest</button>
          </div>
        </form>
      </div>
    </div>
  </LecturerLayout>
</template>
