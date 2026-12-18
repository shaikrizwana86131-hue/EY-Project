(function () {
  const toastRoot = document.getElementById('toast-root');
  window.showToast = function (message, type) {
    if (!toastRoot) {
      window.alert(message);
      return;
    }
    const toast = document.createElement('div');
    toast.className = `toast align-items-center text-bg-${type || 'primary'} border-0`;
    toast.setAttribute('role', 'status');
    toast.innerHTML = `<div class="d-flex"><div class="toast-body"></div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button></div>`;
    toast.querySelector('.toast-body').textContent = message;
    toastRoot.appendChild(toast);
    const instance = new bootstrap.Toast(toast, { delay: 3200 });
    toast.addEventListener('hidden.bs.toast', () => toast.remove());
    instance.show();
  };

  document.querySelectorAll('[data-toggle-sidebar]').forEach((button) => {
    button.addEventListener('click', () => {
      const sidebar = document.querySelector('.sidebar');
      const backdrop = document.querySelector('.sidebar-backdrop');
      if (!sidebar) return;
      sidebar.classList.toggle('open');
      if (backdrop) backdrop.classList.toggle('open');
    });
  });
  document.querySelector('.sidebar-backdrop')?.addEventListener('click', () => {
    document.querySelector('.sidebar')?.classList.remove('open');
    document.querySelector('.sidebar-backdrop')?.classList.remove('open');
  });

  document.querySelectorAll('[data-action]').forEach((button) => {
    button.addEventListener('click', () => {
      const action = button.dataset.action;
      if (action === 'logout') {
        (async () => {
          try {
            if (window.SkillSyncApi) await window.SkillSyncApi.post('/auth/logout');
          } catch (error) {
            console.warn(error);
          }
          window.location.href = button.closest('.auth-content') ? 'login.html' : '../login.html';
        })();
      } else {
        showToast(button.dataset.message || 'This demo action is ready to connect to the SkillSync API.');
      }
    });
  });
})();
