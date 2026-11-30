import { createRouter, createWebHistory } from 'vue-router';
import { getAuthToken } from '@/services/api';
import LoginPage from '@/pages/LoginPage.vue';
import CoursesPage from '@/pages/CoursesPage.vue';

const routes = [
  { path: '/', redirect: '/courses' },
  { path: '/login', component: LoginPage, meta: { public: true } },
  { path: '/courses', component: CoursesPage },
  { path: '/courses/:courseId/contests', component: () => import('@/pages/CourseContestsPage.vue') },
  { path: '/problems', component: () => import('@/pages/ProblemBankPage.vue') },
  { path: '/problems/new', component: () => import('@/pages/ProblemEditorPage.vue') },
  { path: '/problems/:problemId/edit', component: () => import('@/pages/ProblemEditorPage.vue') },
  { path: '/contests/:contestId/monitor', component: () => import('@/pages/ContestMonitorPage.vue') }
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
