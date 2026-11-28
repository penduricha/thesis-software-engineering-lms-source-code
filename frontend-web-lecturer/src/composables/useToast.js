import { reactive } from 'vue';

const state = reactive({
  toasts: [],
  confirmDialog: null
});

let nextId = 1;

export function useToast() {
  function notify(message, type = 'info', duration = 3600) {
    const id = nextId++;
    state.toasts.push({ id, message, type });
    if (duration > 0) {
      setTimeout(() => dismiss(id), duration);
    }
  }

  function dismiss(id) {
    const idx = state.toasts.findIndex((t) => t.id === id);
    if (idx !== -1) state.toasts.splice(idx, 1);
  }

  function confirmAction({
    title = 'Xác nhận thao tác',
    message = 'Bạn có chắc chắn muốn thực hiện thao tác này?',
    confirmText = 'Xác nhận',
    cancelText = 'Hủy bỏ',
    danger = false
  }) {
    return new Promise((resolve) => {
      state.confirmDialog = {
        title,
        message,
        confirmText,
        cancelText,
        danger,
        onConfirm: () => {
          state.confirmDialog = null;
          resolve(true);
        },
        onCancel: () => {
          state.confirmDialog = null;
          resolve(false);
        }
      };
    });
  }

  return {
    toastState: state,
    success: (msg) => notify(msg, 'success'),
    error: (msg) => notify(msg, 'error', 5000),
    info: (msg) => notify(msg, 'info'),
    dismiss,
    confirmAction
  };
}
