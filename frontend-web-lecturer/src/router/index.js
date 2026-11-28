import { createRouter, createWebHistory } from 'vue-router';
import { getAuthToken } from '@/services/api';
import LoginPage from '@/pages/LoginPage.vue';
import CoursesPage from '@/pages/CoursesPage.vue';
import ProblemBankPage from '@/pages/ProblemBankPage.vue';
import ProblemEditorPage from '@/pages/ProblemEditorPage.vue';
import CourseContestsPage from '@/pages/CourseContestsPage.vue';
import ContestMonitorPage from '@/pages/ContestMonitorPage.vue';

const routes = [
  { path: '/', redirect: '/courses' },
  { path: '/login', component: LoginPage, meta: { public: true } },
  { path: '/courses', component: CoursesPage },
  { path: '/courses/:courseId/contests', component: CourseContestsPage },
  { path: '/problems', component: ProblemBankPage },
  { path: '/problems/new', component: ProblemEditorPage },
  { path: '/problems/:problemId/edit', component: ProblemEditorPage },
  { path: '/contests/:contestId/monitor', component: ContestMonitorPage }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to) => {
  if (!to.meta.public && !getAuthToken()) {
    return '/login';
  }
  if (to.path === '/login' && getAuthToken()) {
    return '/courses';
  }
  return true;
});

export default router;
