<script setup>
import { useToast } from '@/composables/useToast';

const { toastState, dismiss } = useToast();
</script>

<template>
  <div class="toast-stack" aria-live="polite">
    <transition-group name="toast-anim">
      <div
        v-for="t in toastState.toasts"
        :key="t.id"
        class="toast-item"
        :class="`toast-${t.type}`"
      >
        <span class="toast-dot" />
        <div class="toast-text">{{ t.message }}</div>
        <button class="toast-close" aria-label="Đóng" @click="dismiss(t.id)">×</button>
      </div>
    </transition-group>
  </div>

  <div
    v-if="toastState.confirmDialog"
    class="modal-backdrop"
    @click.self="toastState.confirmDialog.onCancel()"
  >
    <div class="modal-panel" style="max-width: 430px;">
      <h3 style="margin: 0 0 0.45rem; font-size: 1.1rem;">{{ toastState.confirmDialog.title }}</h3>
      <p style="margin: 0 0 1.3rem; color: var(--text-secondary); font-size: 0.92rem;">
        {{ toastState.confirmDialog.message }}
      </p>
      <div style="display: flex; justify-content: flex-end; gap: 0.55rem;">
        <button class="btn btn-secondary" @click="toastState.confirmDialog.onCancel()">
          {{ toastState.confirmDialog.cancelText }}
        </button>
        <button
          class="btn"
          :class="toastState.confirmDialog.danger ? 'btn-danger-solid' : 'btn-primary'"
          @click="toastState.confirmDialog.onConfirm()"
        >
          {{ toastState.confirmDialog.confirmText }}
        </button>
      </div>
    </div>
  </div>
</template>
