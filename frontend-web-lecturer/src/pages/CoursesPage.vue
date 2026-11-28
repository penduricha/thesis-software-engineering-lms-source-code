<script setup>
import { onMounted, ref } from 'vue';
import LecturerLayout from '@/components/LecturerLayout.vue';
import api, { extractErrorMessage } from '@/services/api';
import { SUBJECT_AREAS } from '@/constants/ojConstants';

const courses = ref([]);
const loading = ref(false);
const errorMsg = ref('');
const showCreateModal = ref(false);
const selectedCourseDetail = ref(null);

const form = ref({
  courseCode: '',
  className: '',
  courseName: '',
  subjectArea: 'INTRO_PROG',
  semester: 1,
  startYear: 2026
});

async function loadCourses() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const { data } = await api.get('/courses');
    courses.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  } finally {
    loading.value = false;
  }
}

async function createCourse() {
  errorMsg.value = '';
  try {
    await api.post('/courses', form.value);
    showCreateModal.value = false;
    form.value = {
      courseCode: '',
      className: '',
      courseName: '',
      subjectArea: 'INTRO_PROG',
      semester: 1,
      startYear: 2026
    };
    await loadCourses();
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

async function viewStudents(courseId) {
  try {
    const { data } = await api.get(`/courses/${courseId}`);
    selectedCourseDetail.value = data;
  } catch (err) {
    errorMsg.value = extractErrorMessage(err);
  }
}

onMounted(loadCourses);
</script>

<template>
  <LecturerLayout>
    <div class="page-header">
      <div>
        <h1>Quản Lý Lớp Học Phần</h1>
        <div style="color: var(--text-muted); font-size: 0.9rem;">
          Nhập Môn Lập Trình • Kỹ Thuật Lập Trình • Toán Rời Rạc • Cấu Trúc Dữ Liệu & Giải Thuật
        </div>
      </div>
      <button class="btn btn-primary" @click="showCreateModal = true">+ Mở Lớp Học Phần Mới</button>
    </div>

    <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

    <div v-if="loading" class="card">Đang tải danh sách lớp học phần...</div>

    <div v-else class="grid-2">
      <div v-for="c in courses" :key="c.courseId" class="card">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.5rem;">
          <span class="badge badge-EASY">{{ c.subjectDisplayName }}</span>
          <span style="font-size: 0.82rem; color: var(--text-muted);">
            HK{{ c.semester }} ({{ c.startYear }} - {{ c.endYear }})
          </span>
        </div>
        <h3 style="margin: 0.3rem 0;">{{ c.courseName }}</h3>
        <div style="font-size: 0.9rem; color: var(--text-muted); margin-bottom: 1rem;">
          Mã HP: <strong>{{ c.courseCode }}</strong> • Lớp: <strong>{{ c.className }}</strong> • Sĩ số: <strong>{{ c.studentCount }} SV</strong>
        </div>
        <div style="display: flex; gap: 0.6rem;">
          <router-link :to="`/courses/${c.courseId}/contests`" class="btn btn-primary btn-sm">
            Quản lý Kỳ thi ICPC
          </router-link>
          <button class="btn btn-secondary btn-sm" @click="viewStudents(c.courseId)">
            Danh sách Sinh viên
          </button>
        </div>
      </div>
    </div>

    <div v-if="showCreateModal" class="modal-backdrop" @click.self="showCreateModal = false">
      <div class="modal-panel" style="max-width: 520px;">
        <h3 style="margin-top: 0;">Mở Lớp Học Phần Mới</h3>
        <form @submit.prevent="createCourse">
          <div class="grid-2">
            <div class="form-group">
              <label>Mã học phần</label>
              <input v-model="form.courseCode" class="input" placeholder="VD: IT101-K21A" required />
            </div>
            <div class="form-group">
              <label>Mã lớp sinh viên</label>
              <input v-model="form.className" class="input" placeholder="VD: DHKTPM21A" required />
            </div>
          </div>
          <div class="form-group">
            <label>Tên học phần</label>
            <input v-model="form.courseName" class="input" placeholder="VD: Nhập Môn Lập Trình C/C++" required />
          </div>
          <div class="form-group">
            <label>Nhóm môn học</label>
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
          <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
            <button type="button" class="btn btn-secondary" @click="showCreateModal = false">Hủy</button>
            <button type="submit" class="btn btn-primary">Tạo lớp học phần</button>
          </div>
        </form>
      </div>
    </div>

    <div v-if="selectedCourseDetail" class="modal-backdrop" @click.self="selectedCourseDetail = null">
      <div class="modal-panel">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
          <h3 style="margin: 0;">
            Danh sách sinh viên — {{ selectedCourseDetail.course.courseName }} ({{ selectedCourseDetail.course.className }})
          </h3>
          <button class="btn btn-secondary btn-sm" @click="selectedCourseDetail = null">Đóng</button>
        </div>
        <table class="table">
          <thead>
            <tr>
              <th>MSSV</th>
              <th>Họ và tên</th>
              <th>Giới tính</th>
              <th>Ngày sinh</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in selectedCourseDetail.students" :key="s.studentId">
              <td><code>{{ s.studentId }}</code></td>
              <td>{{ s.fullName }}</td>
              <td>{{ s.gender === 'FEMALE' ? 'Nữ' : 'Nam' }}</td>
              <td>{{ s.dateOfBirth || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </LecturerLayout>
</template>
