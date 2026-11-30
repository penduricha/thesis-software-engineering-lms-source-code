<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { CONTEST_TYPES } from '@/constants/ojConstants';
import { useToast } from '@/composables/useToast';

const route = useRoute();
const toast = useToast();
const courseId = computed(() => Number(route.params.courseId));

const courseInfo = ref(null);
const contests = ref([]);
const bankProblems = ref([]);
const bankSearch = ref('');
const showModal = ref(false);
const editingId = ref(null);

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

const availableBankProblems = computed(() => {
  const q = bankSearch.value.trim().toLowerCase();
  return bankProblems.value.filter((p) => {
    const notPicked = !form.value.selectedProblemIds.includes(p.problemId);
    const matchText =
      !q ||
      p.problemCode.toLowerCase().includes(q) ||
      p.title.toLowerCase().includes(q) ||
      p.subjectDisplayName.toLowerCase().includes(q);
    return notPicked && matchText;
  });
});

const selectedProblemObjects = computed(() => {
  const map = new Map(bankProblems.value.map((p) => [p.problemId, p]));
  return form.value.selectedProblemIds.map((id) => map.get(id)).filter(Boolean);
});

async function loadData() {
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
    toast.error(extractErrorMessage(err));
  }
}

function openCreate() {
  editingId.value = null;
  form.value = defaultForm();
  bankSearch.value = '';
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
    bankSearch.value = '';
    showModal.value = true;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

function addProblemToContest(pid) {
  if (!form.value.selectedProblemIds.includes(pid)) {
    form.value.selectedProblemIds.push(pid);
  }
}

function removeProblemFromContest(idx) {
  form.value.selectedProblemIds.splice(idx, 1);
}

function moveProblem(idx, delta) {
  const target = idx + delta;
  if (target < 0 || target >= form.value.selectedProblemIds.length) return;
  const arr = form.value.selectedProblemIds;
  const tmp = arr[idx];
  arr[idx] = arr[target];
  arr[target] = tmp;
}

function indexToLabel(idx) {
  return String.fromCharCode(65 + idx);
}

async function saveContest() {
  if (form.value.selectedProblemIds.length === 0) {
    toast.error('Vui lòng chọn ít nhất 1 bài tập từ Ngân hàng cho kỳ thi.');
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
      toast.success('Đã cập nhật cấu hình kỳ thi ICPC.');
    } else {
      await api.post('/contests', payload);
      toast.success('Đã tạo kỳ thi ICPC mới thành công.');
    }
    showModal.value = false;
    await loadData();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function removeContest(c) {
  const ok = await toast.confirmAction({
    title: 'Xóa kỳ thi ICPC?',
    message: `Bạn chắc chắn muốn xóa kỳ thi "${c.title}"? Toàn bộ lịch sử bài nộp và bảng xếp hạng của kỳ thi này sẽ bị xóa.`,
    confirmText: 'Xóa kỳ thi',
    danger: true
  });
  if (!ok) return;

  try {
    await api.delete(`/contests/${c.contestId}`);
    toast.success(`Đã xóa kỳ thi "${c.title}".`);
    await loadData();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

onMounted(loadData);
</script>

<template>
  <LecturerLayout>
    <div class="breadcrumb">
      <router-link to="/courses">Lớp học phần</router-link>
      <span>/</span>
      <span>{{ courseInfo?.className || '...' }}</span>
    </div>

    <div class="page-header">
      <div>
        <h1>Quản Lý Kỳ Thi ICPC — {{ courseInfo?.courseName || '...' }}</h1>
        <div class="page-subtitle">
          Lớp: <strong>{{ courseInfo?.className }}</strong> • Mã học phần: <code>{{ courseInfo?.courseCode }}</code> • Sĩ số: {{ courseInfo?.studentCount || 0 }} sinh viên
        </div>
      </div>
      <div style="display: flex; gap: 0.6rem;">
        <router-link to="/courses" class="btn btn-secondary">← Danh sách lớp</router-link>
        <button class="btn btn-primary" @click="openCreate">+ Tạo Contest ICPC Mới</button>
      </div>
    </div>

    <div class="card" style="padding: 0;">
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>Tên Kỳ Thi / Contest</th>
              <th>Hình thức</th>
              <th>Trạng thái</th>
              <th>Thời lượng & Penalty</th>
              <th>Trình biên dịch</th>
              <th>Quy mô</th>
              <th style="text-align: right;">Điều hành</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in contests" :key="c.contestId">
              <td>
                <div style="display: flex; align-items: center; gap: 0.45rem;">
                  <strong>{{ c.title }}</strong>
                  <span v-if="c.passwordProtected" class="badge badge-MEDIUM">🔒 Khóa mật khẩu</span>
                </div>
                <div style="font-size: 0.78rem; color: var(--text-muted); margin-top: 0.15rem;">
                  {{ c.startTime.replace('T', ' ').slice(0, 16) }} → {{ c.endTime.replace('T', ' ').slice(0, 16) }}
                </div>
              </td>
              <td>{{ c.contestType }}</td>
              <td><span class="badge" :class="`badge-${c.status}`">{{ c.status }}</span></td>
              <td>{{ c.durationMinutes }} phút • +{{ c.penaltyMinutes }}p</td>
              <td>
                <span v-if="c.allowC" class="badge badge-ENDED" style="margin-right: 4px;">C11</span>
                <span v-if="c.allowCpp" class="badge badge-ENDED">C++17</span>
              </td>
              <td>{{ c.problemCount }} bài • {{ c.participantCount }} thí sinh</td>
              <td style="text-align: right;">
                <div style="display: inline-flex; gap: 0.45rem;">
                  <router-link :to="`/contests/${c.contestId}/monitor`" class="btn btn-primary btn-sm">
                    Giám sát & Bảng điểm
                  </router-link>
                  <button class="btn btn-secondary btn-sm" @click="openEdit(c)">Sửa</button>
                  <button class="btn btn-danger btn-sm" @click="removeContest(c)">Xóa</button>
                </div>
              </td>
            </tr>
            <tr v-if="contests.length === 0">
              <td colspan="7" class="empty-state">
                <h3>Chưa có kỳ thi hoặc bài luyện tập nào</h3>
                <div>Nhấn "+ Tạo Contest ICPC Mới" để mở phòng thi lập trình C/C++ cho lớp.</div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal Thiết lập Contest với Bộ sắp xếp nhãn A, B, C, D trực quan -->
    <div v-if="showModal" class="modal-backdrop" @click.self="showModal = false">
      <div class="modal-panel" style="max-width: 960px;">
        <h3 style="margin-top: 0; margin-bottom: 0.25rem;">
          {{ editingId ? 'Chỉnh Sửa Cấu Hình Contest ICPC' : 'Thiết Lập Contest ICPC Mới' }}
        </h3>
        <p style="margin-top: 0; color: var(--text-muted); font-size: 0.85rem; margin-bottom: 1.15rem;">
          Cấu hình khung giờ, thời lượng làm bài, mật khẩu phòng và sắp xếp thứ tự bài tập A, B, C, D...
        </p>

        <form @submit.prevent="saveContest">
          <div class="grid-2">
            <div class="form-group">
              <label>Tiêu đề kỳ thi / buổi luyện tập</label>
              <input v-model="form.title" class="input" placeholder="VD: Thi Thực Hành Giữa Kỳ C/C++" required />
            </div>
            <div class="form-group">
              <label>Hình thức tổ chức</label>
              <select v-model="form.contestType" class="select">
                <option v-for="t in CONTEST_TYPES" :key="t.value" :value="t.value">{{ t.label }}</option>
              </select>
            </div>
          </div>

          <div class="grid-2">
            <div class="form-group">
              <label>Thời điểm bắt đầu mở phòng</label>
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
              <label>Mật khẩu phòng thi (tùy chọn)</label>
              <input v-model="form.accessPassword" class="input" placeholder="Để trống nếu mở tự do..." />
            </div>
          </div>

          <div style="display: flex; gap: 1.5rem; margin-bottom: 1.15rem; flex-wrap: wrap; font-size: 0.87rem;">
            <label style="cursor: pointer;"><input v-model="form.allowC" type="checkbox" /> Cho phép C11 (gcc)</label>
            <label style="cursor: pointer;"><input v-model="form.allowCpp" type="checkbox" /> Cho phép C++17 (g++)</label>
            <label v-if="editingId" style="cursor: pointer; color: var(--danger);">
              <input v-model="form.clearPassword" type="checkbox" /> Gỡ bỏ mật khẩu phòng thi hiện tại
            </label>
          </div>

          <!-- Bộ chọn & sắp xếp bài A, B, C, D 2 cột -->
          <div class="grid-2" style="margin-bottom: 1.2rem;">
            <div style="border: 1px solid var(--border); border-radius: 10px; padding: 0.9rem; background: var(--bg-subtle);">
              <div style="font-weight: 700; font-size: 0.85rem; margin-bottom: 0.5rem;">
                Kho Ngân hàng bài tập (Nhấn + để đưa vào đề)
              </div>
              <input
                v-model="bankSearch"
                class="input"
                style="margin-bottom: 0.6rem;"
                placeholder="Tìm bài theo mã hoặc tiêu đề..."
              />
              <div style="max-height: 230px; overflow-y: auto; display: flex; flex-direction: column; gap: 0.4rem;">
                <div
                  v-for="p in availableBankProblems"
                  :key="p.problemId"
                  style="display: flex; justify-content: space-between; align-items: center; background: #fff; padding: 0.5rem 0.65rem; border-radius: 8px; border: 1px solid var(--border); gap: 0.5rem;"
                >
                  <div style="min-width: 0;">
                    <div style="font-size: 0.83rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                      <code>{{ p.problemCode }}</code> — {{ p.title }}
                    </div>
                    <div style="font-size: 0.74rem; color: var(--text-muted);">
                      {{ p.subjectDisplayName }} • {{ p.difficulty }}
                    </div>
                  </div>
                  <button type="button" class="btn btn-primary btn-sm" @click="addProblemToContest(p.problemId)">+ Chọn</button>
                </div>
                <div v-if="availableBankProblems.length === 0" style="text-align: center; padding: 1.2rem; font-size: 0.83rem; color: var(--text-muted);">
                  Không còn bài tập nào phù hợp để thêm.
                </div>
              </div>
            </div>

            <div style="border: 1px solid #bfdbfe; border-radius: 10px; padding: 0.9rem; background: #eff6ff;">
              <div style="font-weight: 700; font-size: 0.85rem; color: #1e40af; margin-bottom: 0.5rem;">
                Đề thi chính thức ({{ selectedProblemObjects.length }} bài — tự động gán A, B, C...)
              </div>
              <div style="max-height: 272px; overflow-y: auto; display: flex; flex-direction: column; gap: 0.45rem;">
                <div
                  v-for="(p, idx) in selectedProblemObjects"
                  :key="p.problemId"
                  style="display: flex; justify-content: space-between; align-items: center; background: #fff; padding: 0.55rem 0.7rem; border-radius: 8px; border: 1px solid #cbd5e1; gap: 0.5rem;"
                >
                  <div style="display: flex; align-items: center; gap: 0.55rem; min-width: 0;">
                    <span style="width: 26px; height: 26px; border-radius: 6px; background: var(--primary); color: #fff; font-weight: 800; font-size: 0.8rem; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0;">
                      {{ indexToLabel(idx) }}
                    </span>
                    <div style="min-width: 0;">
                      <div style="font-size: 0.83rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                        {{ p.title }}
                      </div>
                      <div style="font-size: 0.73rem; color: var(--text-muted);">
                        <code>{{ p.problemCode }}</code> • {{ p.difficulty }}
                      </div>
                    </div>
                  </div>
                  <div style="display: flex; gap: 0.25rem; flex-shrink: 0;">
                    <button type="button" class="btn btn-secondary btn-sm" :disabled="idx === 0" @click="moveProblem(idx, -1)">↑</button>
                    <button type="button" class="btn btn-secondary btn-sm" :disabled="idx === selectedProblemObjects.length - 1" @click="moveProblem(idx, 1)">↓</button>
                    <button type="button" class="btn btn-danger btn-sm" @click="removeProblemFromContest(idx)">×</button>
                  </div>
                </div>
                <div v-if="selectedProblemObjects.length === 0" style="text-align: center; padding: 2rem 1rem; font-size: 0.84rem; color: #3b82f6;">
                  Chưa chọn bài tập nào. Hãy nhấn "+ Chọn" từ cột bên trái.
                </div>
              </div>
            </div>
          </div>

          <div style="display: flex; justify-content: flex-end; gap: 0.55rem;">
            <button type="button" class="btn btn-secondary" @click="showModal = false">Hủy</button>
            <button type="submit" class="btn btn-primary">Lưu Cấu Hình Contest</button>
          </div>
        </form>
      </div>
    </div>
  </LecturerLayout>
</template>
