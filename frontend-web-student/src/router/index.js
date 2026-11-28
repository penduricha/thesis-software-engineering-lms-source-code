import { createRouter, createWebHistory } from 'vue-router';
import { getAuthToken } from '@/services/api';
import LoginPage from '@/pages/LoginPage.vue';
import ContestsListPage from '@/pages/ContestsListPage.vue';
import ContestArenaPage from '@/pages/ContestArenaPage.vue';
import ContestScoreboardPage from '@/pages/ContestScoreboardPage.vue';
import MySubmissionsPage from '@/pages/MySubmissionsPage.vue';

const routes = [
  { path: '/', redirect: '/contests' },
  { path: '/login', component: LoginPage, meta: { public: true } },
  { path: '/contests', component: ContestsListPage },
  { path: '/contests/:contestId/arena', component: ContestArenaPage },
  { path: '/contests/:contestId/scoreboard', component: ContestScoreboardPage },
  { path: '/submissions', component: MySubmissionsPage }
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
    return '/contests';
  }
  return true;
});

export default router;
