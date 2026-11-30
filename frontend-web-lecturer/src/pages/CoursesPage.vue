<script setup>
import { computed, onMounted, ref } from 'vue';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { SUBJECT_AREAS } from '@/constants/ojConstants';
import { useToast } from '@/composables/useToast';

const toast = useToast();
const courses = ref([]);
const totalBankProblems = ref(0);
const loading = ref(false);

const activeSubjectFilter = ref('ALL');
const searchQuery = ref('');

const showCreateModal = ref(false);
const selectedCourseDetail = ref(null);
const studentSearch = ref('');

const form = ref({
  courseCode: '',
  className: '',
  courseName: '',
  subjectArea: 'INTRO_PROG',
  semester: 1,
  startYear: 2026
});

const totalStudentsCount = computed(() =>
  courses.value.reduce((acc, c) => acc + (c.studentCount || 0), 0)
);

const filteredCourses = computed(() => {
  const q = searchQuery.value.trim().toLowerCase();
  return courses.value.filter((c) => {
    const matchSubject = activeSubjectFilter.value === 'ALL' || c.subjectArea === activeSubjectFilter.value;
    const matchText =
      !q ||
      c.courseName.toLowerCase().includes(q) ||
      c.courseCode.toLowerCase().includes(q) ||
      c.className.toLowerCase().includes(q);
    return matchSubject && matchText;
  });
});

const filteredStudentsInModal = computed(() => {
  if (!selectedCourseDetail.value) return [];
  const q = studentSearch.value.trim().toLowerCase();
  if (!q) return selectedCourseDetail.value.students;
  return selectedCourseDetail.value.students.filter(
    (s) => s.studentId.toLowerCase().includes(q) || s.fullName.toLowerCase().includes(q)
  );
});

async function loadOverview() {
  loading.value = true;
  try {
    const [courseRes, probRes] = await Promise.all([
      api.get('/courses'),
      api.get('/problems')
    ]);
    courses.value = courseRes.data;
    totalBankProblems.value = probRes.data.length;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  } finally {
    loading.value = false;
  }
}

async function createCourse() {
  try {
    await api.post('/courses', form.value);
    showCreateModal.value = false;
    toast.success(`Đã mở lớp học phần "${form.value.courseName}" thành công.`);
    form.value = {
      courseCode: '',
      className: '',
      courseName: '',
      subjectArea: 'INTRO_PROG',
      semester: 1,
      startYear: 2026
    };
    await loadOverview();
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

async function viewStudents(courseId) {
  studentSearch.value = '';
  try {
    const { data } = await api.get(`/courses/${courseId}`);
    selectedCourseDetail.value = data;
  } catch (err) {
    toast.error(extractErrorMessage(err));
  }
}

onMounted(loadOverview);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>Bảng Điều Khiển Lớp Học Phần</h1>
        <div class="page-subtitle">
          Tổ chức lớp học, danh sách sinh viên và kỳ thi lập trình C/C++ theo 4 nhóm môn cốt lõi
        </div>
      </div>
      <div style="display: flex; gap: 0.6rem;">
        <router-link to="/problems/new" class="btn btn-secondary">+ Soạn bài tập mới</router-link>
        <button class="btn btn-primary" @click="showCreateModal = true">+ Mở Lớp Học Phần Mới</button>
      </div>
    </div>

    <!-- KPI Strip -->
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Lớp học phần phụ trách</div>
        <div class="kpi-value">{{ courses.length }}</div>
        <div class="kpi-meta">Đang hoạt động trong học kỳ</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Tổng quy mô sinh viên</div>
        <div class="kpi-value">{{ totalStudentsCount }}</div>
        <div class="kpi-meta">Đã đồng bộ danh sách lớp</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Ngân hàng bài tập C/C++</div>
        <div class="kpi-value">{{ totalBankProblems }}</div>
        <div class="kpi-meta">Sẵn sàng gán vào kỳ thi ICPC</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Chế độ chấm mặc định</div>
        <div class="kpi-value" style="font-size: 1.25rem; color: var(--primary); padding-top: 0.25rem;">Pure ICPC</div>
        <div class="kpi-meta">AC 100% test • Phạt sai +20p</div>
      </div>
    </div>

    <!-- Thanh lọc môn học & tìm kiếm nhanh -->
    <div class="card" style="padding: 0.9rem 1.15rem; display: flex; justify-content: space-between; align-items: center; gap: 1rem; flex-wrap: wrap;">
      <div class="segmented-tabs">
        <button
          class="seg-btn"
          :class="{ active: activeSubjectFilter === 'ALL' }"
          @click="activeSubjectFilter = 'ALL'"
        >
          Tất cả ({{ courses.length }})
        </button>
        <button
          v-for="s in SUBJECT_AREAS"
          :key="s.value"
          class="seg-btn"
          :class="{ active: activeSubjectFilter === s.value }"
          @click="activeSubjectFilter = s.value"
        >
          {{ s.label }}
        </button>
      </div>

      <div style="min-width: 250px; flex: 0 1 300px;">
        <input
          v-model="searchQuery"
          class="input"
          placeholder="Tìm theo mã lớp, tên học phần..."
        />
      </div>
    </div>

    <div v-if="loading" class="card">Đang tải dữ liệu lớp học phần...</div>

    <div v-else-if="filteredCourses.length === 0" class="card empty-state">
      <h3>Không tìm thấy lớp học phần nào</h3>
      <div>Hãy thử đổi bộ lọc môn học hoặc mở một lớp học phần mới.</div>
    </div>

    <div v-else class="grid-2">
      <div v-for="c in filteredCourses" :key="c.courseId" class="card card-interactive" style="margin-bottom: 0; display: flex; flex-direction: column; justify-content: space-between;">
        <div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.65rem;">
            <span class="badge" :class="`subj-${c.subjectArea}`">{{ c.subjectDisplayName }}</span>
            <span style="font-size: 0.8rem; color: var(--text-muted); font-weight: 500;">
              HK{{ c.semester }} • {{ c.startYear }}–{{ c.endYear }}
            </span>
          </div>

          <h3 style="margin: 0 0 0.45rem; font-size: 1.15rem; letter-spacing: -0.01em;">
            {{ c.courseName }}
          </h3>

          <div style="display: flex; gap: 1.1rem; flex-wrap: wrap; font-size: 0.85rem; color: var(--text-secondary); margin-bottom: 1.15rem;">
            <span>Mã HP: <code>{{ c.courseCode }}</code></span>
            <span>Lớp: <strong>{{ c.className }}</strong></span>
            <span>Sĩ số: <strong>{{ c.studentCount }} sinh viên</strong></span>
          </div>
        </div>

        <div style="display: flex; justify-content: space-between; align-items: center; padding-top: 0.9rem; border-top: 1px solid var(--border); gap: 0.6rem;">
          <button class="btn btn-secondary btn-sm" @click="viewStudents(c.courseId)">
            Xem danh sách lớp ({{ c.studentCount }})
          </button>
          <router-link :to="`/courses/${c.courseId}/contests`" class="btn btn-primary btn-sm">
            Quản lý Kỳ thi ICPC →
          </router-link>
        </div>
      </div>
    </div>

    <!-- Modal Tạo Lớp Học Phần -->
    <div v-if="showCreateModal" class="modal-backdrop" @click.self="showCreateModal = false">
      <div class="modal-panel" style="max-width: 540px;">
        <h3 style="margin-top: 0; margin-bottom: 0.25rem;">Mở Lớp Học Phần Mới</h3>
        <p style="margin-top: 0; color: var(--text-muted); font-size: 0.86rem; margin-bottom: 1.2rem;">
          Khởi tạo không gian lớp học để quản lý sinh viên và tổ chức các kỳ thi lập trình C/C++.
        </p>
        <form @submit.prevent="createCourse">
          <div class="grid-2">
            <div class="form-group">
              <label>Mã học phần</label>
              <input v-model="form.courseCode" class="input" placeholder="VD: IT101-K21A" required />
            </div>
            <div class="form-group">
              <label>Mã lớp danh nghĩa</label>
              <input v-model="form.className" class="input" placeholder="VD: DHKTPM21A" required />
            </div>
          </div>
          <div class="form-group">
            <label>Tên học phần hiển thị</label>
            <input v-model="form.courseName" class="input" placeholder="VD: Nhập Môn Lập Trình C/C++" required />
          </div>
          <div class="form-group">
            <label>Nhóm môn chuyên ngành</label>
            <select v-model="form.subjectArea" class="select">
              <option v-for="s in SUBJECT_AREAS" :key="s.value" :value="s.value">{{ s.label }}</option>
            </select>
          </div>
          <div class="grid-2">
            <div class="form-group">
              <label>Học kỳ</label>
              <select v-model.number="form.semester" class="select">
                <option :value="1">Học kỳ 1</option>
                <option :value="2">Học kỳ 2</option>
                <option :value="3">Học kỳ Hè</option>
              </select>
            </div>
            <div class="form-group">
              <label>Năm bắt đầu</label>
              <input v-model.number="form.startYear" type="number" class="input" min="2024" max="2040" required />
            </div>
          </div>
          <div style="display: flex; justify-content: flex-end; gap: 0.55rem; margin-top: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showCreateModal = false">Hủy</button>
            <button type="submit" class="btn btn-primary">Khởi tạo lớp học phần</button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal Danh sách Sinh viên -->
    <div v-if="selectedCourseDetail" class="modal-backdrop" @click.self="selectedCourseDetail = null">
      <div class="modal-panel" style="max-width: 760px;">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1rem;">
          <div>
            <h3 style="margin: 0;">
              {{ selectedCourseDetail.course.courseName }} ({{ selectedCourseDetail.course.className }})
            </h3>
            <div style="font-size: 0.84rem; color: var(--text-muted);">
              Tổng số: {{ selectedCourseDetail.students.length }} sinh viên trong danh sách lớp
            </div>
          </div>
          <button class="btn btn-secondary btn-sm" @click="selectedCourseDetail = null">Đóng</button>
        </div>

        <div style="margin-bottom: 0.9rem;">
          <input
            v-model="studentSearch"
            class="input"
            placeholder="Tìm nhanh theo MSSV hoặc họ tên sinh viên..."
          />
        </div>

        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>STT</th>
                <th>MSSV</th>
                <th>Họ và tên sinh viên</th>
                <th>Phái</th>
                <th>Ngày sinh</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(s, idx) in filteredStudentsInModal" :key="s.studentId">
                <td>{{ idx + 1 }}</td>
                <td><code>{{ s.studentId }}</code></td>
                <td><strong>{{ s.fullName }}</strong></td>
                <td>{{ s.gender === 'FEMALE' ? 'Nữ' : 'Nam' }}</td>
                <td>{{ s.dateOfBirth || '—' }}</td>
              </tr>
              <tr v-if="filteredStudentsInModal.length === 0">
                <td colspan="5" style="text-align: center; color: var(--text-muted);">Không tìm thấy sinh viên phù hợp.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </LecturerLayout>
</template>
