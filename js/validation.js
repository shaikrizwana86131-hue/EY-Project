(function () {
  document.querySelectorAll('.password-toggle').forEach((button) => {
    button.addEventListener('click', () => {
      const input = document.getElementById(button.dataset.target);
      if (!input) return;
      const visible = input.type === 'password';
      input.type = visible ? 'text' : 'password';
      button.innerHTML = `<i class="fa-regular ${visible ? 'fa-eye-slash' : 'fa-eye'}"></i>`;
      button.setAttribute('aria-label', visible ? 'Hide password' : 'Show password');
    });
  });

  function openOtpVerificationModal(email) {
    document.getElementById('otp-verify-modal')?.remove();
    const modal = document.createElement('div');
    modal.id = 'otp-verify-modal';
    modal.className = 'modal fade';
    modal.tabIndex = -1;
    modal.innerHTML = `
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 rounded-4">
          <div class="modal-header">
            <div>
              <span class="eyebrow">Email verification</span>
              <h2 class="modal-title h5 fw-bold mt-1">Verify your email address</h2>
            </div>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
          </div>
          <form id="otp-verify-form">
            <div class="modal-body">
              <p class="small text-muted-custom">Enter the 6-digit verification code sent to <strong>${email.replace(/[<>&"']/g, '')}</strong>.</p>
              <label class="form-label" for="verify-otp-code">6-digit OTP</label>
              <input class="form-control" id="verify-otp-code" type="text" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" placeholder="123456" required>
              <div id="otp-verify-feedback" class="small mt-2"></div>
            </div>
            <div class="modal-footer justify-content-between">
              <button type="button" class="btn btn-outline-primary btn-sm" id="resend-otp-btn">Resend OTP</button>
              <button type="submit" class="btn btn-primary">Verify &amp; continue</button>
            </div>
          </form>
        </div>
      </div>`;
    document.body.appendChild(modal);
    const instance = new bootstrap.Modal(modal, { backdrop: 'static' });
    instance.show();
    modal.addEventListener('hidden.bs.modal', () => modal.remove(), { once: true });

    const feedback = modal.querySelector('#otp-verify-feedback');
    modal.querySelector('#otp-verify-form').addEventListener('submit', async (event) => {
      event.preventDefault();
      const otp = modal.querySelector('#verify-otp-code').value.trim();
      feedback.textContent = '';
      try {
        await window.SkillSyncApi.post('/auth/verify-email', { email, otp });
        showToast('Email verified. You can now log in.', 'success');
        instance.hide();
        setTimeout(() => { window.location.href = 'login.html'; }, 600);
      } catch (error) {
        feedback.className = 'small mt-2 text-danger';
        feedback.textContent = error.message;
      }
    });

    modal.querySelector('#resend-otp-btn').addEventListener('click', async () => {
      feedback.textContent = '';
      try {
        await window.SkillSyncApi.post('/auth/resend-otp', { email });
        feedback.className = 'small mt-2 text-success';
        feedback.textContent = 'A new OTP has been sent to your email.';
      } catch (error) {
        feedback.className = 'small mt-2 text-danger';
        feedback.textContent = error.message;
      }
    });
  }

  function openForgotPasswordModal() {
    document.getElementById('forgot-password-modal')?.remove();
    const modal = document.createElement('div');
    modal.id = 'forgot-password-modal';
    modal.className = 'modal fade';
    modal.tabIndex = -1;
    modal.innerHTML = `
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 rounded-4">
          <div class="modal-header">
            <div>
              <span class="eyebrow">Account recovery</span>
              <h2 class="modal-title h5 fw-bold mt-1">Reset your password</h2>
            </div>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
          </div>
          <div class="modal-body">
            <form id="forgot-step-email">
              <p class="small text-muted-custom">Enter your registered email address to receive a password reset OTP.</p>
              <label class="form-label" for="reset-email">Email address</label>
              <input class="form-control mb-3" id="reset-email" type="email" required placeholder="you@college.edu">
              <button class="btn btn-primary w-100" type="submit">Send reset OTP</button>
            </form>
            <form id="forgot-step-reset" hidden>
              <p class="small text-muted-custom">Enter the 6-digit reset OTP and choose your new password.</p>
              <label class="form-label" for="reset-otp">Reset OTP</label>
              <input class="form-control mb-3" id="reset-otp" type="text" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" required placeholder="123456">
              <label class="form-label" for="reset-new-password">New password</label>
              <input class="form-control mb-3" id="reset-new-password" type="password" minlength="8" required placeholder="Upper, lower, digit & special char">
              <label class="form-label" for="reset-confirm-password">Confirm new password</label>
              <input class="form-control mb-3" id="reset-confirm-password" type="password" minlength="8" required>
              <button class="btn btn-primary w-100" type="submit">Reset password</button>
            </form>
            <div id="forgot-feedback" class="small mt-3"></div>
          </div>
        </div>
      </div>`;
    document.body.appendChild(modal);
    const instance = new bootstrap.Modal(modal);
    instance.show();
    modal.addEventListener('hidden.bs.modal', () => modal.remove(), { once: true });

    let targetEmail = '';
    const stepEmail = modal.querySelector('#forgot-step-email');
    const stepReset = modal.querySelector('#forgot-step-reset');
    const feedback = modal.querySelector('#forgot-feedback');

    stepEmail.addEventListener('submit', async (event) => {
      event.preventDefault();
      targetEmail = modal.querySelector('#reset-email').value.trim();
      feedback.textContent = '';
      try {
        await window.SkillSyncApi.get('/auth/csrf');
        const res = await window.SkillSyncApi.post('/auth/forgot-password', { email: targetEmail });
        feedback.className = 'small mt-3 text-success';
        feedback.textContent = res.message || 'If the email is eligible, reset instructions were sent.';
        stepEmail.hidden = true;
        stepReset.hidden = false;
      } catch (error) {
        feedback.className = 'small mt-3 text-danger';
        feedback.textContent = error.message;
      }
    });

    stepReset.addEventListener('submit', async (event) => {
      event.preventDefault();
      const otp = modal.querySelector('#reset-otp').value.trim();
      const newPassword = modal.querySelector('#reset-new-password').value;
      const confirmPassword = modal.querySelector('#reset-confirm-password').value;
      if (newPassword !== confirmPassword) {
        feedback.className = 'small mt-3 text-danger';
        feedback.textContent = 'Passwords do not match.';
        return;
      }
      feedback.textContent = '';
      try {
        await window.SkillSyncApi.post('/auth/verify-reset-otp', { email: targetEmail, otp });
        await window.SkillSyncApi.post('/auth/reset-password', {
          email: targetEmail,
          otp,
          newPassword,
          confirmPassword
        });
        showToast('Password reset successful. Please log in.', 'success');
        instance.hide();
      } catch (error) {
        feedback.className = 'small mt-3 text-danger';
        feedback.textContent = error.message;
      }
    });
  }

  const login = document.getElementById('login-form');
  if (login) login.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (!login.reportValidity()) return;
    const submitBtn = login.querySelector('button[type="submit"]');
    if (submitBtn) submitBtn.disabled = true;
    try {
      await window.SkillSyncApi.get('/auth/csrf');
      await window.SkillSyncApi.post('/auth/login', {
        email: document.getElementById('email').value,
        password: document.getElementById('password').value
      });
      showToast('Login successful.', 'success');
      setTimeout(() => { window.location.href = 'pages/dashboard.html'; }, 500);
    } catch (error) {
      showToast(error.message, 'danger');
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });

  const register = document.getElementById('register-form');
  if (register) register.addEventListener('submit', async (event) => {
    event.preventDefault();
    const password = document.getElementById('password');
    const confirm = document.getElementById('confirm-password');
    const strongPattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,100}$/;
    if (!strongPattern.test(password.value)) {
      password.setCustomValidity('Use 8+ chars with uppercase, lowercase, number, and special character.');
      password.reportValidity();
      password.addEventListener('input', () => password.setCustomValidity(''), { once: true });
      return;
    }
    if (password.value !== confirm.value) {
      confirm.setCustomValidity('Passwords do not match.');
      confirm.reportValidity();
      confirm.addEventListener('input', () => confirm.setCustomValidity(''), { once: true });
      return;
    }
    if (!register.reportValidity()) return;
    const submitBtn = register.querySelector('button[type="submit"]');
    if (submitBtn) submitBtn.disabled = true;
    try {
      await window.SkillSyncApi.get('/auth/csrf');
      const email = document.getElementById('email').value.trim();
      const result = await window.SkillSyncApi.post('/auth/register', {
        fullName: document.getElementById('full-name').value.trim(),
        email,
        password: password.value,
        confirmPassword: confirm.value,
        collegeName: document.getElementById('college').value.trim(),
        department: document.getElementById('department').value,
        graduationYear: document.getElementById('year')?.value || null
      });
      showToast(result.message || 'Registration successful.', 'success');
      openOtpVerificationModal(email);
    } catch (error) {
      showToast(error.message, 'danger');
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });

  const forgot = document.querySelector('[data-forgot-password]');
  forgot?.addEventListener('click', (event) => {
    event.preventDefault();
    openForgotPasswordModal();
  });
})();
