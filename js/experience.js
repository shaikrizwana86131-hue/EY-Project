(function () {
  const storage = {
    read(key, fallback) {
      try {
        const value = JSON.parse(localStorage.getItem(`skillsync.${key}`));
        return value === null ? fallback : value;
      } catch {
        return fallback;
      }
    },
    write(key, value) {
      try {
        localStorage.setItem(`skillsync.${key}`, JSON.stringify(value));
        return true;
      } catch {
        return false;
      }
    }
  };
  window.SkillSyncStorage = storage;

  const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[character]));
  window.SkillSyncEscape = escapeHtml;

  const dateKey = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;

  function initials(name) {
    const parts = String(name || 'SS').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return 'SS';
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
  }

  const navItems = [
    { label: 'Dashboard', href: 'dashboard.html', icon: 'fa-house' },
    { label: 'Assessments', href: 'assessment.html', icon: 'fa-clipboard-check' },
    { label: 'Skill gaps', href: 'skill-gap.html', icon: 'fa-chart-simple' },
    { label: 'Learning plan', href: 'recommendations.html', icon: 'fa-route' },
    { label: 'Career explorer', href: 'job-roles.html', icon: 'fa-briefcase' },
    { label: 'Placement readiness', href: 'placement-readiness.html', icon: 'fa-bullseye' },
    { label: 'Career toolkit', href: 'career-toolkit.html', icon: 'fa-toolbox' },
    { label: 'My profile', href: 'profile.html', icon: 'fa-user' }
  ];

  async function ensureAuthenticated() {
    if (!window.SkillSyncApi) return null;
    try {
      const me = await window.SkillSyncApi.get('/auth/me');
      const user = me?.data;
      if (user) {
        window.SkillSyncCurrentUser = user;
        const abbr = initials(user.fullName);
        document.querySelectorAll('.sidebar-profile strong').forEach((el) => { el.textContent = user.fullName; });
        document.querySelectorAll('.sidebar-profile span.text-muted-custom').forEach((el) => {
          el.textContent = user.role === 'ADMIN' ? 'Admin' : 'Student';
        });
        document.querySelectorAll('.sidebar-profile .avatar, .topbar .avatar').forEach((el) => {
          el.textContent = abbr;
        });
        if (user.role === 'ADMIN') {
          const sidebarNav = document.querySelector('.sidebar-nav');
          if (sidebarNav && !sidebarNav.querySelector('a[href="admin.html"]')) {
            const adminLink = document.createElement('a');
            adminLink.className = 'sidebar-link';
            adminLink.href = 'admin.html';
            adminLink.innerHTML = '<i class="fa-solid fa-shield-halved"></i>Admin analytics';
            if (window.location.pathname.split('/').pop() === 'admin.html') {
              adminLink.classList.add('active');
            }
            sidebarNav.appendChild(adminLink);
          }
        }
      }
      return user;
    } catch (error) {
      if (error.status === 401 || error.message?.toLowerCase().includes('authentication')) {
        window.location.href = '../login.html';
      }
      return null;
    }
  }

  function addSharedNavigation() {
    const sidebarNav = document.querySelector('.sidebar-nav');
    if (sidebarNav && !sidebarNav.querySelector('a[href="career-toolkit.html"]')) {
      const link = document.createElement('a');
      link.className = 'sidebar-link';
      link.href = 'career-toolkit.html';
      link.dataset.toolkitLink = '';
      link.innerHTML = '<i class="fa-solid fa-toolbox"></i>Career toolkit';
      sidebarNav.appendChild(link);
    }
    const activePath = window.location.pathname.split('/').pop();
    document.querySelectorAll('.sidebar-link').forEach((link) => {
      if (link.getAttribute('href') === activePath) {
        link.classList.add('active');
      }
    });
  }

  function renderGlobalSearch() {
    let topbar = document.querySelector('.topbar > .d-flex:last-child');
    if (!topbar) {
      const header = document.querySelector('.topbar');
      const avatar = header?.querySelector(':scope > a.avatar');
      if (header && avatar) {
        topbar = document.createElement('div');
        topbar.className = 'd-flex align-items-center gap-3';
        header.replaceChild(topbar, avatar);
        topbar.appendChild(avatar);
      }
    }
    if (!topbar || document.getElementById('global-search-trigger')) return;

    const searchButton = document.createElement('button');
    searchButton.type = 'button';
    searchButton.id = 'global-search-trigger';
    searchButton.className = 'utility-button search-trigger';
    searchButton.setAttribute('aria-label', 'Search SkillSync');
    searchButton.title = 'Search (Ctrl+K)';
    searchButton.innerHTML = '<i class="fa-solid fa-magnifying-glass"></i><span>Search</span><kbd>Ctrl K</kbd>';

    const themeButton = document.createElement('button');
    themeButton.type = 'button';
    themeButton.id = 'theme-toggle';
    themeButton.className = 'utility-button';
    themeButton.setAttribute('aria-label', 'Switch to dark theme');
    themeButton.innerHTML = '<i class="fa-regular fa-moon"></i>';

    const notificationButton = document.createElement('button');
    notificationButton.type = 'button';
    notificationButton.id = 'notification-trigger';
    notificationButton.className = 'utility-button notification-trigger';
    notificationButton.setAttribute('aria-label', 'Open notifications');
    notificationButton.innerHTML = '<i class="fa-regular fa-bell"></i><span class="notification-count" hidden></span>';

    topbar.prepend(searchButton, notificationButton, themeButton);

    const dialog = document.createElement('dialog');
    dialog.id = 'global-search-dialog';
    dialog.className = 'search-dialog';
    dialog.innerHTML = '<form method="dialog" class="search-dialog-head"><i class="fa-solid fa-magnifying-glass text-purple"></i><input id="global-search-input" type="search" placeholder="Search pages, roles, and tools..." aria-label="Search SkillSync"><button class="utility-button" aria-label="Close search"><i class="fa-solid fa-xmark"></i></button></form><div id="global-search-results" class="search-results"></div><div class="search-hint"><span>Navigate anywhere in SkillSync</span><kbd>ESC</kbd></div>';
    document.body.appendChild(dialog);

    const searchInput = dialog.querySelector('#global-search-input');
    const results = dialog.querySelector('#global-search-results');
    const searchable = [
      ...navItems,
      { label: 'Resume analyzer (PDF / DOCX)', href: 'career-toolkit.html#resume', icon: 'fa-file-arrow-up' },
      { label: 'Mock interview practice', href: 'career-toolkit.html#interview', icon: 'fa-microphone-lines' },
      { label: 'Coding practice tracker', href: 'career-toolkit.html#coding', icon: 'fa-code' },
      { label: 'Weekly learning calendar', href: 'career-toolkit.html#calendar', icon: 'fa-calendar-week' },
      { label: 'Download readiness report', href: 'placement-readiness.html', icon: 'fa-file-pdf' }
    ];

    window.SkillSyncApi?.get('/career-roles').then((res) => {
      (res?.data || []).forEach((role) => {
        searchable.push({
          label: `Role: ${role.name}`,
          href: `skill-gap.html?roleId=${role.id}`,
          icon: 'fa-briefcase'
        });
      });
    }).catch(() => {});

    function updateResults() {
      const query = searchInput.value.trim().toLowerCase();
      const matches = searchable.filter((item) => item.label.toLowerCase().includes(query)).slice(0, 8);
      results.innerHTML = matches.length
        ? matches.map((item) => `<a class="search-result" href="${escapeHtml(item.href)}"><span class="icon-box"><i class="fa-solid ${escapeHtml(item.icon)}"></i></span><span>${escapeHtml(item.label)}</span><i class="fa-solid fa-arrow-up-right-from-square ms-auto"></i></a>`).join('')
        : '<p class="text-muted-custom small p-3 mb-0">No matching pages or roles.</p>';
    }

    searchButton.addEventListener('click', () => {
      dialog.showModal();
      updateResults();
      searchInput.focus();
    });
    searchInput.addEventListener('input', updateResults);
    dialog.addEventListener('click', (event) => {
      if (event.target === dialog) dialog.close();
    });
    document.addEventListener('keydown', (event) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k' || event.key === '/' && !/INPUT|TEXTAREA|SELECT/.test(document.activeElement.tagName)) {
        event.preventDefault();
        if (!dialog.open) {
          dialog.showModal();
          updateResults();
        }
        searchInput.focus();
      }
    });
  }

  async function renderNotifications() {
    const trigger = document.getElementById('notification-trigger');
    if (!trigger || !window.SkillSyncApi) return;

    const panel = document.createElement('section');
    panel.id = 'notification-panel';
    panel.className = 'notification-panel';
    panel.hidden = true;
    panel.setAttribute('aria-label', 'Notifications');
    trigger.parentElement.style.position = 'relative';
    trigger.parentElement.appendChild(panel);

    let notifications = [];
    async function load() {
      try {
        const res = await window.SkillSyncApi.get('/notifications');
        notifications = res?.data || [];
      } catch {
        notifications = [];
      }
      draw();
    }

    function draw() {
      const unread = notifications.filter((item) => !item.read).length;
      const count = trigger.querySelector('.notification-count');
      count.textContent = unread;
      count.hidden = unread === 0;
      panel.innerHTML = `<div class="notification-heading"><strong>Notifications</strong></div>${notifications.length ? notifications.map((item) => `
        <div class="notification-item ${item.read ? '' : 'unread'}" data-notification="${item.id}">
          <span class="notification-dot"></span>
          <span class="flex-grow-1"><strong>${escapeHtml(item.title)}</strong><small>${escapeHtml(item.message)}</small></span>
          ${item.read ? '' : `<button type="button" class="notification-mark" data-mark-one="${item.id}">Read</button>`}
        </div>`).join('') : '<p class="small text-muted-custom p-3 mb-0">No notifications yet.</p>'}`;

      panel.querySelectorAll('[data-mark-one]').forEach((btn) => btn.addEventListener('click', async (event) => {
        event.stopPropagation();
        try {
          await window.SkillSyncApi.patch(`/notifications/${btn.dataset.markOne}/read`);
          await load();
        } catch (err) {
          window.showToast?.(err.message, 'danger');
        }
      }));
    }

    trigger.addEventListener('click', (event) => {
      event.stopPropagation();
      panel.hidden = !panel.hidden;
    });
    document.addEventListener('click', (event) => {
      if (!panel.contains(event.target) && !trigger.contains(event.target)) panel.hidden = true;
    });
    await load();
  }

  function setupTheme() {
    const button = document.getElementById('theme-toggle');
    if (!button) return;
    const applyTheme = (theme) => {
      document.documentElement.dataset.theme = theme;
      button.innerHTML = theme === 'dark' ? '<i class="fa-regular fa-sun"></i>' : '<i class="fa-regular fa-moon"></i>';
      button.setAttribute('aria-label', `Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`);
    };
    applyTheme(storage.read('theme', 'light'));
    button.addEventListener('click', () => {
      const theme = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
      storage.write('theme', theme);
      applyTheme(theme);
    });
  }

  function setupReport() {
    document.querySelectorAll('[data-download-report]').forEach((button) => button.addEventListener('click', () => {
      window.showToast('Use "Save as PDF" in the print dialog to download your report.', 'success');
      window.setTimeout(() => window.print(), 150);
    }));
  }

  function renderResumeReport(result) {
    const container = document.getElementById('resume-analysis-result');
    if (!container || !result) return;
    const renderBadges = (items, cls) => items?.length
      ? items.map((item) => `<span class="badge ${cls} me-1 mb-1">${escapeHtml(item)}</span>`).join('')
      : '<span class="text-muted-custom small">None detected</span>';
    const renderMatches = (items, cls) => items?.length
      ? items.map((item) => `<span class="badge ${cls} me-1 mb-1">${escapeHtml(item.skillName)}</span>`).join('')
      : '<span class="text-muted-custom small">None</span>';
    const renderList = (items, fallback) => items?.length
      ? `<ul class="small ps-3 mb-2">${items.map((item) => `<li>${escapeHtml(item)}</li>`).join('')}</ul>`
      : `<p class="small text-muted-custom mb-2">${fallback}</p>`;
    const renderResources = (items) => items?.length
      ? `<ul class="small ps-3 mb-0">${items.map((r) => `<li><a href="${escapeHtml(r.url)}" target="_blank" rel="noopener noreferrer" class="text-purple fw-semibold">${escapeHtml(r.title)}</a> (${escapeHtml(r.provider)})</li>`).join('')}</ul>`
      : '<p class="small text-muted-custom mb-0">No extra resources needed for missing skills.</p>';

    container.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-2">
        <strong class="small">${escapeHtml(result.originalFilename)} · ${escapeHtml(result.careerRoleName || 'Target Role')}</strong>
        <span class="badge-soft">${Math.round(Number(result.coverageScore || 0))}% match</span>
      </div>
      <p class="small text-muted-custom mb-2">${escapeHtml(result.analysisSummary || '')}</p>
      <div class="mb-2"><strong class="small d-block mb-1">Extracted technical skills (${(result.extractedSkills || []).length})</strong>${renderBadges(result.extractedSkills, 'text-bg-light border text-dark')}</div>
      <div class="row g-2 mb-2">
        <div class="col-sm-6"><strong class="small d-block mb-1 text-success">Matched role skills</strong>${renderMatches(result.matchedSkills, 'text-bg-success')}</div>
        <div class="col-sm-6"><strong class="small d-block mb-1 text-danger">Missing role skills</strong>${renderMatches(result.missingSkills, 'text-bg-danger')}</div>
      </div>
      <div class="mb-1"><strong class="small d-block">Education</strong>${renderList(result.education, 'No education lines detected.')}</div>
      <div class="mb-1"><strong class="small d-block">Qualifications &amp; certifications</strong>${renderList(result.qualifications, 'No certifications detected.')}</div>
      <div class="mb-1"><strong class="small d-block">Projects</strong>${renderList(result.projects, 'No project entries detected.')}</div>
      <div><strong class="small d-block mb-1">Recommended learning resources</strong>${renderResources(result.recommendedResources)}</div>
    `;
  }

  async function setupToolkit() {
    const form = document.getElementById('resume-review-form');
    if (!form) return;

    const roleSelect = document.getElementById('resume-role');
    const fileInput = document.getElementById('resume-file');
    const fileStatus = document.getElementById('resume-file-status');
    const progressWrap = document.getElementById('resume-upload-progress-wrap');
    const progressBar = document.getElementById('resume-upload-progress');
    const submitBtn = document.getElementById('resume-submit-btn');
    const historyRoot = document.getElementById('resume-history');
    const historyCount = document.getElementById('resume-history-count');

    try {
      const [rolesRes, profileRes] = await Promise.all([
        window.SkillSyncApi.get('/career-roles'),
        window.SkillSyncApi.get('/profile').catch(() => null)
      ]);
      const roles = rolesRes?.data || [];
      const primaryRoleId = profileRes?.data?.preferredRoles?.[0]?.careerRoleId;
      roleSelect.innerHTML = roles.map((role) => `<option value="${role.id}" ${role.id === primaryRoleId ? 'selected' : ''}>${escapeHtml(role.name)}</option>`).join('');
    } catch (error) {
      roleSelect.innerHTML = '<option value="">Could not load roles</option>';
    }

    async function loadResumeRecords() {
      try {
        const res = await window.SkillSyncApi.get('/resume/records');
        const records = res?.data || [];
        if (historyCount) historyCount.textContent = `${records.length} saved`;
        const savedResumesNode = document.getElementById('saved-resumes');
        if (savedResumesNode) savedResumesNode.textContent = String(records.length);
        if (!records.length) {
          historyRoot.innerHTML = '<p class="small text-muted-custom mb-0">No resume analyses saved yet. Upload a PDF or DOCX above.</p>';
          return;
        }
        renderResumeReport(records[0]);
        historyRoot.innerHTML = records.slice(0, 5).map((rec) => `
          <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
            <div>
              <strong class="small d-block">${escapeHtml(rec.originalFilename)}</strong>
              <span class="small text-muted-custom">${escapeHtml(rec.careerRoleName || '')} · ${(rec.extractedSkills || []).length} skills · ${new Date(rec.analyzedAt).toLocaleString()}</span>
            </div>
            <div class="d-flex align-items-center gap-2">
              <span class="badge-soft">${Math.round(Number(rec.coverageScore || 0))}%</span>
              <button type="button" class="btn btn-sm btn-outline-primary" data-view-resume="${rec.recordId}">View</button>
            </div>
          </div>`).join('');
        historyRoot.querySelectorAll('[data-view-resume]').forEach((btn) => {
          btn.addEventListener('click', () => {
            const found = records.find((r) => String(r.recordId) === btn.dataset.viewResume);
            if (found) renderResumeReport(found);
          });
        });
      } catch (error) {
        historyRoot.innerHTML = `<p class="small text-danger mb-0">${escapeHtml(error.message)}</p>`;
      }
    }
    await loadResumeRecords();

    fileInput.addEventListener('change', () => {
      const file = fileInput.files[0];
      if (!file) return;
      const allowed = /\.(pdf|docx)$/i.test(file.name);
      const maxSize = 10 * 1024 * 1024;
      if (!allowed || file.size > maxSize) {
        fileInput.value = '';
        fileStatus.textContent = allowed ? 'Choose a file smaller than 10 MB.' : 'Only PDF (.pdf) and Word (.docx) resumes are supported.';
        fileStatus.className = 'small text-danger mt-2';
        window.showToast(fileStatus.textContent, 'warning');
        return;
      }
      fileStatus.className = 'small text-success mt-2';
      fileStatus.textContent = `${file.name} (${Math.max(1, Math.round(file.size / 1024))} KB) ready for upload.`;
    });

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!fileInput.files.length) {
        fileInput.reportValidity();
        return;
      }
      const formData = new FormData();
      formData.append('file', fileInput.files[0]);
      if (roleSelect.value) {
        formData.append('careerRoleId', roleSelect.value);
      }
      submitBtn.disabled = true;
      progressWrap.hidden = false;
      progressBar.style.width = '10%';
      fileStatus.className = 'small text-muted-custom mt-2';
      fileStatus.textContent = 'Uploading and extracting resume text with Apache Tika...';
      try {
        const res = await window.SkillSyncApi.upload('/resume/upload', formData, (pct) => {
          progressBar.style.width = `${Math.max(10, pct)}%`;
        });
        progressBar.style.width = '100%';
        fileStatus.className = 'small text-success mt-2';
        fileStatus.textContent = res?.message || 'Resume analyzed and saved to MySQL.';
        window.showToast('Resume analyzed and saved.', 'success');
        if (res?.data) renderResumeReport(res.data);
        await loadResumeRecords();
      } catch (error) {
        fileStatus.className = 'small text-danger mt-2';
        fileStatus.textContent = error.message;
        window.showToast(error.message, 'danger');
      } finally {
        submitBtn.disabled = false;
        setTimeout(() => { progressWrap.hidden = true; progressBar.style.width = '0%'; }, 900);
      }
    });

    // Mock Interview Practice
    const interviewBtn = document.getElementById('next-interview-question');
    const interviewSave = document.getElementById('interview-save');
    const interviewCategory = document.getElementById('interview-category');
    const interviewQuestionNode = document.getElementById('interview-question');
    const interviewAnswerNode = document.getElementById('interview-answer');
    const interviewRatingNode = document.getElementById('interview-rating');
    const interviewSessionsList = document.getElementById('interview-sessions-list');
    let interviewQuestions = [];
    let interviewIndex = 0;

    async function loadInterviewSessions() {
      try {
        const res = await window.SkillSyncApi.get('/practice/interviews/sessions');
        const sessions = res?.data || [];
        interviewSessionsList.innerHTML = sessions.length
          ? `<strong class="small d-block mb-2">Recent saved sessions (${sessions.length})</strong>` + sessions.slice(0, 3).map((s) => `
            <div class="py-1 border-bottom small">
              <strong>${escapeHtml(s.questionPrompt || s.category || 'Practice')}</strong>
              <div class="text-muted-custom">Confidence ${s.confidenceScore}/5 · ${new Date(s.practicedAt).toLocaleString()}</div>
            </div>`).join('')
          : '<p class="small text-muted-custom mb-0">No interview sessions saved yet.</p>';
      } catch {
        interviewSessionsList.innerHTML = '';
      }
    }

    if (interviewBtn) {
      try {
        const qRes = await window.SkillSyncApi.get('/practice/interviews/questions');
        interviewQuestions = qRes?.data || [];
        if (interviewQuestions.length) {
          interviewCategory.textContent = interviewQuestions[0].category || 'Practice question';
          interviewQuestionNode.textContent = interviewQuestions[0].prompt;
        } else {
          interviewQuestionNode.textContent = 'No interview questions available.';
        }
      } catch (err) {
        interviewQuestionNode.textContent = err.message;
      }
      await loadInterviewSessions();

      interviewBtn.addEventListener('click', () => {
        if (!interviewQuestions.length) return;
        interviewIndex = (interviewIndex + 1) % interviewQuestions.length;
        const current = interviewQuestions[interviewIndex];
        interviewCategory.textContent = current.category || 'Practice question';
        interviewQuestionNode.textContent = current.prompt;
        interviewAnswerNode.value = '';
        interviewAnswerNode.focus();
      });

      interviewSave.addEventListener('click', async () => {
        if (!interviewQuestions.length) return;
        const current = interviewQuestions[interviewIndex];
        const answerText = interviewAnswerNode.value.trim();
        const confidenceScore = Number(interviewRatingNode.value);
        if (answerText.length < 10) {
          window.showToast('Write at least 10 characters before saving your interview answer.', 'warning');
          return;
        }
        try {
          await window.SkillSyncApi.post(`/practice/interviews/questions/${current.id}/sessions`, {
            answer: answerText,
            confidenceScore,
            reflectionNotes: ''
          });
          interviewAnswerNode.value = '';
          window.showToast('Interview practice session saved to MySQL.', 'success');
          await loadInterviewSessions();
        } catch (err) {
          window.showToast(err.message, 'danger');
        }
      });
    }

    // Coding Practice Tracker
    const codingForm = document.getElementById('coding-log-form');
    if (codingForm) {
      const codingSelect = document.getElementById('coding-question');
      const codingStatement = document.getElementById('coding-problem-statement');
      const codingCode = document.getElementById('coding-code');
      const codingCount = document.getElementById('coding-count');
      const codingEntries = document.getElementById('coding-entries');
      let codingQuestions = [];

      function showSelectedQuestion() {
        const q = codingQuestions.find((item) => String(item.id) === codingSelect.value);
        if (!q) return;
        codingStatement.textContent = `${q.topic} (${q.difficulty}): ${q.problemStatement}`;
        if (!codingCode.value.trim() && q.starterCode) {
          codingCode.value = q.starterCode;
        }
      }

      async function loadCodingAttempts() {
        try {
          const res = await window.SkillSyncApi.get('/practice/coding/attempts');
          const attempts = res?.data || [];
          codingCount.textContent = String(attempts.length);
          const solvedTotalNode = document.getElementById('solved-total');
          if (solvedTotalNode) solvedTotalNode.textContent = String(attempts.length);
          codingEntries.innerHTML = attempts.length
            ? attempts.slice(0, 4).map((a) => `<div class="activity-item"><span class="activity-dot"><i class="fa-solid fa-code"></i></span><div class="flex-grow-1"><strong class="small">${escapeHtml(a.questionTitle)}</strong><div class="small text-muted-custom">${escapeHtml(a.language)} · ${new Date(a.submittedAt).toLocaleString()}</div></div></div>`).join('')
            : '<p class="small text-muted-custom mb-0">Submit a coding attempt above to track it in MySQL.</p>';
        } catch {
          codingEntries.innerHTML = '';
        }
      }

      try {
        const qRes = await window.SkillSyncApi.get('/practice/coding/questions');
        codingQuestions = qRes?.data || [];
        codingSelect.innerHTML = codingQuestions.map((q) => `<option value="${q.id}">${escapeHtml(q.title)} (${escapeHtml(q.difficulty)})</option>`).join('');
        showSelectedQuestion();
      } catch (err) {
        codingStatement.textContent = err.message;
      }
      await loadCodingAttempts();

      codingSelect.addEventListener('change', () => {
        const q = codingQuestions.find((item) => String(item.id) === codingSelect.value);
        if (q) {
          codingStatement.textContent = `${q.topic} (${q.difficulty}): ${q.problemStatement}`;
          codingCode.value = q.starterCode || '';
        }
      });

      codingForm.addEventListener('submit', async (event) => {
        event.preventDefault();
        if (!codingForm.reportValidity()) return;
        const questionId = codingSelect.value;
        const language = document.getElementById('coding-language').value;
        const sourceCode = codingCode.value.trim();
        const reflection = document.getElementById('coding-reflection').value.trim();
        try {
          await window.SkillSyncApi.post(`/practice/coding/questions/${questionId}/attempts`, {
            language,
            sourceCode,
            reflection
          });
          document.getElementById('coding-reflection').value = '';
          window.showToast('Coding attempt saved.', 'success');
          await loadCodingAttempts();
        } catch (err) {
          window.showToast(err.message, 'danger');
        }
      });
    }

    // Weekly calendar + progress summary
    const calendarForm = document.getElementById('calendar-form');
    if (calendarForm) {
      const list = document.getElementById('calendar-events');
      const weekLabel = document.getElementById('week-label');
      const weekStart = new Date();
      const dayIndex = (weekStart.getDay() + 6) % 7;
      weekStart.setDate(weekStart.getDate() - dayIndex);
      const weekKey = dateKey(weekStart);
      weekLabel.textContent = weekStart.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
      const weekdayNames = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];
      const eventsKey = `calendar-${weekKey}`;
      let events = storage.read(eventsKey, [
        { id: 'plan-mon', day: 0, time: '09:00', title: 'Core skill study', done: false },
        { id: 'plan-wed', day: 2, time: '16:00', title: 'Coding practice', done: false }
      ]);
      function renderCal() {
        list.innerHTML = weekdayNames.map((day, index) => {
          const items = events.filter((item) => item.day === index).sort((a, b) => a.time.localeCompare(b.time));
          return `<div class="calendar-day"><div class="calendar-day-name">${day}</div><div class="calendar-day-events">${items.length ? items.map((item) => `<label class="calendar-event ${item.done ? 'is-complete' : ''}"><input type="checkbox" data-calendar-done="${escapeHtml(item.id)}" ${item.done ? 'checked' : ''}><span><strong>${escapeHtml(item.title)}</strong><small>${escapeHtml(item.time)}</small></span></label>`).join('') : '<span class="small text-muted-custom">No study block planned</span>'}</div></div>`;
        }).join('');
        list.querySelectorAll('[data-calendar-done]').forEach((checkbox) => checkbox.addEventListener('change', () => {
          events = events.map((item) => item.id === checkbox.dataset.calendarDone ? { ...item, done: checkbox.checked } : item);
          storage.write(eventsKey, events);
          renderCal();
        }));
      }
      calendarForm.addEventListener('submit', (event) => {
        event.preventDefault();
        if (!calendarForm.reportValidity()) return;
        const formData = new FormData(calendarForm);
        events.push({ id: `event-${Date.now()}`, day: Number(formData.get('day')), time: formData.get('time'), title: formData.get('title'), done: false });
        storage.write(eventsKey, events);
        calendarForm.reset();
        renderCal();
        window.showToast('Study block added.', 'success');
      });
      renderCal();
    }

    try {
      const progRes = await window.SkillSyncApi.get('/progress');
      const milestonesNode = document.getElementById('milestones-total');
      if (milestonesNode && progRes?.data) {
        milestonesNode.textContent = String(progRes.data.milestonesCompleted || 0);
      }
    } catch {}
  }

  async function start() {
    addSharedNavigation();
    renderGlobalSearch();
    setupTheme();
    setupReport();
    await ensureAuthenticated();
    await renderNotifications();
    await setupToolkit();
    document.getElementById('activity-complete')?.addEventListener('click', () => {
      const streakNode = document.getElementById('learning-streak');
      const next = (Number(storage.read('learning-streak', 1)) || 1) + 1;
      storage.write('learning-streak', next);
      if (streakNode) streakNode.textContent = String(next);
      window.showToast('Learning session recorded.', 'success');
    });
    window.dispatchEvent(new CustomEvent('skillsync:ready'));
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start);
  else start();
})();
