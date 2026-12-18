(function () {
  const esc = (v) => (window.SkillSyncEscape ? window.SkillSyncEscape(v) : String(v ?? ''));
  const LEVEL_PERCENT = { BEGINNER: 25, INTERMEDIATE: 50, ADVANCED: 75, EXPERT: 100 };
  const LEVEL_LABEL = { BEGINNER: 'Beginner', INTERMEDIATE: 'Intermediate', ADVANCED: 'Advanced', EXPERT: 'Expert' };
  const levelToPercent = (lvl) => LEVEL_PERCENT[lvl] || 0;

  async function initDashboardPage() {
    const greeting = document.getElementById('dash-greeting');
    if (!greeting) return;

    const dateEl = document.getElementById('dash-date');
    if (dateEl) {
      dateEl.textContent = new Date().toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' });
    }

    try {
      const [dashRes, resultsRes, resumesRes, rolesRes] = await Promise.all([
        window.SkillSyncApi.get('/dashboard'),
        window.SkillSyncApi.get('/assessments/results').catch(() => ({ data: [] })),
        window.SkillSyncApi.get('/resume/records').catch(() => ({ data: [] })),
        window.SkillSyncApi.get('/career-roles').catch(() => ({ data: [] }))
      ]);
      const data = dashRes?.data;
      if (!data) return;

      const profile = data.profile || {};
      const progress = data.progress || {};
      const readiness = data.readiness || {};

      const firstName = (profile.fullName || 'Student').split(/\s+/)[0];
      greeting.textContent = `Welcome back, ${firstName}`;
      const subtitle = document.getElementById('dash-subtitle');
      if (subtitle) {
        subtitle.textContent = readiness.primaryCareerRole
          ? `Tracking your readiness toward ${readiness.primaryCareerRole}.`
          : 'Select a target career role in My profile to unlock role-specific skill gap tracking.';
      }

      document.getElementById('stat-skills').textContent = String(progress.skillsTracked ?? 0);
      document.getElementById('stat-skills-badge').textContent = `${progress.skillsWithAssessmentEvidence ?? 0} assessed`;
      document.getElementById('stat-assessments').textContent = String(progress.assessmentsCompleted ?? 0);
      document.getElementById('stat-assessments-badge').textContent = `Avg ${Math.round(progress.averageAssessmentScore ?? 0)}%`;
      const score = Math.round(Number(readiness.readinessScore ?? 0));
      document.getElementById('stat-readiness').textContent = `${score}%`;
      document.getElementById('stat-readiness-band').textContent = readiness.readinessBand || 'FOUNDATION';
      document.getElementById('stat-milestones').textContent = `${progress.roadmapCompletionPercent ?? 0}%`;
      document.getElementById('stat-milestones-badge').textContent = `${progress.milestonesCompleted ?? 0}/${progress.totalMilestones ?? 0} steps`;

      document.getElementById('prog-overall-label').textContent = `${score}%`;
      document.getElementById('prog-band-label').textContent = (readiness.readinessBand || 'FOUNDATION').replace('_', ' ');
      document.getElementById('prog-overall-bar').style.width = `${score}%`;

      const profilePct = Math.round(Number(readiness.profileCompletionPercent ?? 0));
      const skillPct = Math.round(Number(readiness.skillCoverageScore ?? 0));
      const assessPct = Math.round(Number(readiness.averageAssessmentScore ?? 0));
      const roadmapPct = Math.round(Number(readiness.roadmapCompletionPercent ?? 0));

      document.getElementById('prog-profile-label').textContent = `${profilePct}%`;
      document.getElementById('prog-profile-bar').style.width = `${profilePct}%`;
      document.getElementById('prog-skills-label').textContent = `${skillPct}%`;
      document.getElementById('prog-skills-bar').style.width = `${skillPct}%`;
      document.getElementById('prog-assessments-label').textContent = `${assessPct}%`;
      document.getElementById('prog-assessments-bar').style.width = `${assessPct}%`;
      document.getElementById('prog-roadmap-label').textContent = `${roadmapPct}%`;
      document.getElementById('prog-roadmap-bar').style.width = `${roadmapPct}%`;

      // Recommended / Target Role skills
      const recContainer = document.getElementById('dash-recommended-skills');
      const targetRoleLabel = document.getElementById('dash-target-role');
      const preferredRoleId = profile.preferredRoles?.[0]?.careerRoleId || rolesRes?.data?.[0]?.id;
      if (preferredRoleId) {
        const gapRes = await window.SkillSyncApi.get(`/skill-gap/${preferredRoleId}`).catch(() => null);
        const gap = gapRes?.data;
        if (gap) {
          targetRoleLabel.textContent = `For ${gap.careerRoleName}`;
          const items = [...(gap.missingSkills || []), ...(gap.skillsToImprove || []), ...(gap.skillsMeetingRequirement || [])].slice(0, 4);
          recContainer.innerHTML = items.length
            ? items.map((item) => {
                const pct = levelToPercent(item.currentLevel);
                return `<div class="skill-row"><span class="skill-name">${esc(item.skillName)}</span><div class="progress"><div class="progress-bar" style="width:${pct}%"></div></div><span class="skill-score">${pct}%</span></div>`;
              }).join('')
            : '<p class="small text-muted-custom mb-0">No role skill requirements found.</p>';
        }
      }

      // Recent Activity
      const actContainer = document.getElementById('dash-recent-activity');
      const activities = [];
      (resultsRes?.data || []).slice(0, 3).forEach((item) => {
        activities.push({
          icon: 'fa-clipboard-check',
          title: `${item.assessmentTitle} (${item.scorePercent}%)`,
          meta: `${item.correctAnswers}/${item.totalQuestions} correct · ${new Date(item.submittedAt).toLocaleString()}`,
          badge: `${item.scorePercent}%`
        });
      });
      (resumesRes?.data || []).slice(0, 2).forEach((rec) => {
        activities.push({
          icon: 'fa-file-arrow-up',
          title: `Analyzed ${rec.originalFilename}`,
          meta: `${rec.careerRoleName || ''} · ${new Date(rec.analyzedAt).toLocaleString()}`,
          badge: `${Math.round(Number(rec.coverageScore || 0))}% match`
        });
      });
      actContainer.innerHTML = activities.length
        ? activities.map((act) => `
          <div class="activity-item">
            <span class="activity-dot"><i class="fa-solid ${act.icon}"></i></span>
            <div class="flex-grow-1"><strong class="small">${esc(act.title)}</strong><div class="small text-muted-custom">${esc(act.meta)}</div></div>
            <span class="badge-soft">${esc(act.badge)}</span>
          </div>`).join('')
        : '<p class="small text-muted-custom mb-0">Complete an assessment or upload a resume to see your activity here.</p>';
    } catch (error) {
      if (error.status !== 401) {
        window.showToast?.(error.message, 'danger');
      }
    }
  }

  async function initJobRolesPage() {
    const roleGrid = document.getElementById('role-grid');
    if (!roleGrid) return;

    const search = document.getElementById('role-search');
    const filter = document.getElementById('role-filter');
    const empty = document.getElementById('empty-filter');
    const initialQuery = new URLSearchParams(window.location.search).get('search');
    if (initialQuery && search) search.value = initialQuery;

    let allRoles = [];
    let comparedRoles = [];
    const comparePanel = document.createElement('section');
    comparePanel.className = 'role-comparison panel card-surface mb-4';
    comparePanel.hidden = true;
    roleGrid.parentElement.insertBefore(comparePanel, roleGrid);

    try {
      const res = await window.SkillSyncApi.get('/career-roles');
      allRoles = res?.data || [];
      const skillNames = [...new Set(allRoles.flatMap((r) => (r.requiredSkills || []).map((s) => s.skillName)))].sort();
      if (filter) {
        filter.innerHTML = '<option value="all">All skill areas</option>' + skillNames.map((s) => `<option value="${esc(s.toLowerCase())}">${esc(s)}</option>`).join('');
      }
    } catch (error) {
      roleGrid.innerHTML = `<p class="text-danger small">${esc(error.message)}</p>`;
      return;
    }

    async function renderComparison() {
      if (!comparedRoles.length) {
        comparePanel.hidden = true;
        return;
      }
      if (comparedRoles.length === 1) {
        comparePanel.hidden = false;
        comparePanel.innerHTML = `<div class="panel-title"><div><h2>Compare career paths</h2><span class="small text-muted-custom">Selected: ${esc(comparedRoles[0].name)}. Choose one more role to compare side by side.</span></div><button type="button" class="btn btn-sm btn-outline-primary" data-clear-compare>Clear</button></div>`;
        comparePanel.querySelector('[data-clear-compare]').addEventListener('click', () => {
          comparedRoles = [];
          renderComparison();
          render();
        });
        return;
      }
      try {
        const res = await window.SkillSyncApi.get(`/career-roles/compare?firstRoleId=${comparedRoles[0].id}&secondRoleId=${comparedRoles[1].id}`);
        const cmp = res?.data;
        comparePanel.hidden = false;
        const shared = cmp?.commonSkills || [];
        const only1 = cmp?.firstRoleSpecificSkills || [];
        const only2 = cmp?.secondRoleSpecificSkills || [];
        const firstName = cmp?.firstRole?.name || comparedRoles[0].name;
        const secondName = cmp?.secondRole?.name || comparedRoles[1].name;
        comparePanel.innerHTML = `
          <div class="panel-title">
            <div><h2>${esc(firstName)} vs ${esc(secondName)}</h2><span class="small text-muted-custom">Live role comparison from SkillSync catalog</span></div>
            <button type="button" class="btn btn-sm btn-outline-primary" data-clear-compare>Clear comparison</button>
          </div>
          <div class="row g-3 small">
            <div class="col-md-4"><strong class="d-block mb-2">Shared skills (${shared.length})</strong>${shared.map((s) => `<span class="badge text-bg-light border text-dark me-1 mb-1">${esc(s.skillName)}</span>`).join('') || '<span class="text-muted-custom">None</span>'}</div>
            <div class="col-md-4"><strong class="d-block mb-2">Only ${esc(firstName)} (${only1.length})</strong>${only1.map((s) => `<span class="badge text-bg-light border text-dark me-1 mb-1">${esc(s.skillName)}</span>`).join('') || '<span class="text-muted-custom">None</span>'}</div>
            <div class="col-md-4"><strong class="d-block mb-2">Only ${esc(secondName)} (${only2.length})</strong>${only2.map((s) => `<span class="badge text-bg-light border text-dark me-1 mb-1">${esc(s.skillName)}</span>`).join('') || '<span class="text-muted-custom">None</span>'}</div>
          </div>`;
        comparePanel.querySelector('[data-clear-compare]').addEventListener('click', () => {
          comparedRoles = [];
          renderComparison();
          render();
        });
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    }

    function render() {
      const query = (search?.value || '').trim().toLowerCase();
      const category = filter?.value || 'all';
      const roles = allRoles.filter((role) => {
        const skills = (role.requiredSkills || []).map((s) => s.skillName);
        const matchesText = `${role.name} ${role.description || ''} ${skills.join(' ')}`.toLowerCase().includes(query);
        const matchesCategory = category === 'all' || skills.some((s) => s.toLowerCase() === category);
        return matchesText && matchesCategory;
      });
      roleGrid.innerHTML = roles.map((role) => {
        const skills = (role.requiredSkills || []).map((s) => s.skillName);
        const isCompared = comparedRoles.some((c) => c.id === role.id);
        return `
          <div class="col-md-6 col-xl-4 role-result">
            <article class="role-card card-surface">
              <div class="d-flex justify-content-between align-items-start mb-3">
                <span class="icon-box"><i class="${esc(role.iconClass || 'fa-solid fa-briefcase')}"></i></span>
                <span class="badge-soft">${esc(role.demandLevel || 'Career role')}</span>
              </div>
              <h2 class="h5 fw-bold">${esc(role.name)}</h2>
              <p class="text-muted-custom small">${esc(role.description || '')}</p>
              <div class="role-skills mb-3">${skills.slice(0, 6).map((s) => `<span class="badge">${esc(s)}</span>`).join('')}</div>
              <a class="btn btn-outline-primary w-100 mb-2" href="skill-gap.html?roleId=${role.id}">Explore skill gap <i class="fa-solid fa-arrow-right ms-1"></i></a>
              <button type="button" class="btn btn-sm ${isCompared ? 'btn-primary' : 'btn-outline-primary'} w-100" data-compare-role="${role.id}">
                <i class="fa-solid fa-scale-balanced me-1"></i>${isCompared ? 'Added to comparison' : 'Add to comparison'}
              </button>
            </article>
          </div>`;
      }).join('');
      if (empty) empty.style.display = roles.length ? 'none' : 'block';
      roleGrid.querySelectorAll('[data-compare-role]').forEach((btn) => btn.addEventListener('click', () => {
        const role = allRoles.find((r) => String(r.id) === btn.dataset.compareRole);
        if (!role) return;
        if (comparedRoles.some((c) => c.id === role.id)) {
          comparedRoles = comparedRoles.filter((c) => c.id !== role.id);
        } else if (comparedRoles.length < 2) {
          comparedRoles.push(role);
        } else {
          window.showToast?.('Compare up to two roles at a time.', 'warning');
          return;
        }
        renderComparison();
        render();
      }));
    }

    search?.addEventListener('input', render);
    filter?.addEventListener('change', render);
    render();
  }

  async function initAssessmentsPage() {
    const grid = document.getElementById('assessment-grid');
    if (!grid) return;

    const categorySelect = document.getElementById('assessment-category');
    const progressTitle = document.getElementById('assessment-progress-title');
    const progressBar = document.getElementById('assessment-progress-bar');
    const historyList = document.getElementById('assessment-history-list');

    let assessments = [];
    let results = [];

    async function loadData() {
      const [listRes, resRes] = await Promise.all([
        window.SkillSyncApi.get('/assessments'),
        window.SkillSyncApi.get('/assessments/results').catch(() => ({ data: [] }))
      ]);
      assessments = listRes?.data || [];
      results = resRes?.data || [];

      const categories = [...new Set(assessments.map((a) => a.category).filter(Boolean))];
      const currentVal = categorySelect.value;
      categorySelect.innerHTML = '<option value="all">All categories</option>' + categories.map((c) => `<option value="${esc(c)}">${esc(c)}</option>`).join('');
      if (categories.includes(currentVal)) categorySelect.value = currentVal;

      const completedIds = new Set(results.map((r) => r.assessmentId));
      const pct = assessments.length ? Math.round((completedIds.size / assessments.length) * 100) : 0;
      if (progressTitle) progressTitle.textContent = `${completedIds.size} of ${assessments.length} assessments completed`;
      if (progressBar) progressBar.style.width = `${pct}%`;

      renderGrid();
      renderHistory();
    }

    function renderGrid() {
      const cat = categorySelect.value;
      const items = assessments.filter((a) => cat === 'all' || a.category === cat);
      grid.innerHTML = items.map((a) => {
        const latest = results.find((r) => r.assessmentId === a.id);
        const pct = latest ? latest.scorePercent : 0;
        const status = latest ? `${latest.correctAnswers}/${latest.totalQuestions}` : 'Not taken';
        return `
          <div class="col-md-6 col-xl-4">
            <article class="assessment-card card-surface">
              <div class="d-flex justify-content-between align-items-start mb-3">
                <span class="icon-box"><i class="fa-solid fa-clipboard-check"></i></span>
                <span class="badge-soft">${esc(status)}</span>
              </div>
              <h2 class="h5 fw-bold">${esc(a.title)}</h2>
              <div class="assessment-meta mb-2"><span>${esc(a.skillName || a.category)}</span><span><i class="fa-regular fa-clock me-1"></i>${a.durationMinutes || 20} min</span></div>
              <p class="small text-muted-custom mb-3">${esc(a.description || '')}</p>
              <div class="progress mb-2"><div class="progress-bar" style="width:${pct}%"></div></div>
              <div class="assessment-meta mb-3"><span>Latest score</span><strong>${latest ? `${pct}%` : '—'}</strong></div>
              <button type="button" class="btn ${latest ? 'btn-outline-primary' : 'btn-primary'} w-100" data-start-assessment="${a.id}">
                ${latest ? 'Retake assessment' : 'Start assessment'}
              </button>
            </article>
          </div>`;
      }).join('');

      grid.querySelectorAll('[data-start-assessment]').forEach((btn) => {
        btn.addEventListener('click', () => openAssessmentModal(btn.dataset.startAssessment));
      });
    }

    function renderHistory() {
      if (!historyList) return;
      historyList.innerHTML = results.length
        ? results.slice(0, 8).map((r) => `
          <div class="activity-item">
            <span class="activity-dot"><i class="fa-solid fa-check"></i></span>
            <div class="flex-grow-1"><strong class="small">${esc(r.assessmentTitle)}</strong><div class="small text-muted-custom">${r.correctAnswers}/${r.totalQuestions} correct · ${new Date(r.submittedAt).toLocaleString()}</div></div>
            <span class="badge-soft">${r.scorePercent}%</span>
          </div>`).join('')
        : '<p class="small text-muted-custom mb-0">No assessments submitted yet.</p>';
    }

    async function openAssessmentModal(assessmentId) {
      try {
        const res = await window.SkillSyncApi.get(`/assessments/${assessmentId}`);
        const a = res?.data;
        if (!a || !a.questions?.length) {
          window.showToast?.('This assessment has no questions configured.', 'warning');
          return;
        }
        const modal = document.createElement('div');
        modal.className = 'modal fade';
        modal.tabIndex = -1;
        modal.innerHTML = `
          <div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable">
            <div class="modal-content border-0 rounded-4">
              <div class="modal-header">
                <div><span class="eyebrow">${esc(a.category)} · ${esc(a.difficulty)}</span><h2 class="modal-title h5 fw-bold mt-1">${esc(a.title)}</h2></div>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <form id="real-quiz-form">
                <div class="modal-body">
                  ${a.questions.map((q, idx) => `
                    <fieldset class="mb-4">
                      <legend class="h6 fw-bold">${idx + 1}. ${esc(q.prompt)}</legend>
                      ${['A', 'B', 'C', 'D'].map((optKey, oIdx) => {
                        const optText = [q.optionA, q.optionB, q.optionC, q.optionD][oIdx];
                        if (!optText) return '';
                        return `<label class="quiz-option"><input class="form-check-input me-2" type="radio" name="q-${q.id}" value="${optKey}" required>${esc(optKey)}. ${esc(optText)}</label>`;
                      }).join('')}
                    </fieldset>`).join('')}
                </div>
                <div class="modal-footer">
                  <button type="button" class="btn btn-outline-primary" data-bs-dismiss="modal">Cancel</button>
                  <button type="submit" class="btn btn-primary">Submit answers</button>
                </div>
              </form>
            </div>
          </div>`;
        document.body.appendChild(modal);
        const instance = new bootstrap.Modal(modal);
        instance.show();
        modal.addEventListener('hidden.bs.modal', () => modal.remove(), { once: true });

        modal.querySelector('#real-quiz-form').addEventListener('submit', async (ev) => {
          ev.preventDefault();
          const formData = new FormData(ev.currentTarget);
          const answers = a.questions.map((q) => ({
            questionId: q.id,
            selectedOption: formData.get(`q-${q.id}`)
          }));
          try {
            const subRes = await window.SkillSyncApi.post(`/assessments/${a.id}/submissions`, { answers });
            const r = subRes?.data;
            modal.querySelector('.modal-body').innerHTML = `
              <div class="text-center py-3">
                <span class="icon-box mb-3"><i class="fa-solid fa-circle-check"></i></span>
                <h3 class="h4 fw-bold">Score: ${r.scorePercent}% (${r.correctAnswers}/${r.totalQuestions} correct)</h3>
                <p class="text-muted-custom mb-3">Assessed proficiency: <strong>${esc(r.assessedLevel)}</strong></p>
                <div class="text-start">
                  ${(r.answers || []).map((ans, idx) => `
                    <div class="p-2 mb-2 rounded border small ${ans.correct ? 'border-success-subtle bg-success-subtle' : 'border-danger-subtle bg-danger-subtle'}">
                      <strong>Q${idx + 1}:</strong> Your answer ${esc(ans.selectedOption)} · Correct ${esc(ans.correctOption)}
                      ${ans.explanation ? `<div class="text-muted-custom mt-1">${esc(ans.explanation)}</div>` : ''}
                    </div>`).join('')}
                </div>
              </div>`;
            modal.querySelector('.modal-footer').innerHTML = '<button type="button" class="btn btn-primary" data-bs-dismiss="modal">Done</button>';
            window.showToast?.('Assessment score saved to MySQL.', 'success');
            await loadData();
          } catch (err) {
            window.showToast?.(err.message, 'danger');
          }
        });
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    }

    categorySelect?.addEventListener('change', renderGrid);
    await loadData();
  }

  async function initSkillGapPage() {
    const roleSelect = document.getElementById('gap-role');
    const comparison = document.getElementById('skill-comparison');
    const canvas = document.getElementById('skill-gap-chart');
    if (!roleSelect || !comparison) return;

    let chart = null;
    try {
      const [rolesRes, profileRes] = await Promise.all([
        window.SkillSyncApi.get('/career-roles'),
        window.SkillSyncApi.get('/profile').catch(() => null)
      ]);
      const roles = rolesRes?.data || [];
      roleSelect.innerHTML = roles.map((r) => `<option value="${r.id}">${esc(r.name)}</option>`).join('');

      const params = new URLSearchParams(window.location.search);
      const paramRoleId = params.get('roleId');
      const paramRoleName = params.get('role');
      const preferredId = profileRes?.data?.preferredRoles?.[0]?.careerRoleId;
      if (paramRoleId && roles.some((r) => String(r.id) === paramRoleId)) {
        roleSelect.value = paramRoleId;
      } else if (paramRoleName) {
        const match = roles.find((r) => r.name.toLowerCase() === paramRoleName.toLowerCase());
        if (match) roleSelect.value = String(match.id);
      } else if (preferredId && roles.some((r) => r.id === preferredId)) {
        roleSelect.value = String(preferredId);
      }
    } catch (err) {
      window.showToast?.(err.message, 'danger');
      return;
    }

    async function loadGap() {
      const roleId = roleSelect.value;
      if (!roleId) return;
      try {
        const [gapRes, histRes] = await Promise.all([
          window.SkillSyncApi.get(`/skill-gap/${roleId}`),
          window.SkillSyncApi.get(`/skill-gap/${roleId}/history`).catch(() => ({ data: [] }))
        ]);
        const gap = gapRes?.data;
        if (!gap) return;

        const allItems = [
          ...(gap.missingSkills || []),
          ...(gap.skillsToImprove || []),
          ...(gap.skillsMeetingRequirement || [])
        ];

        comparison.innerHTML = allItems.map((item) => {
          const cur = levelToPercent(item.currentLevel);
          const req = levelToPercent(item.requiredLevel);
          const rem = Math.max(0, req - cur);
          return `
            <div class="compare-row">
              <div class="compare-label">${esc(item.skillName)} ${item.core ? '<span class="badge text-bg-light border text-dark">Core</span>' : ''}</div>
              <div class="progress">
                <div class="progress-bar" style="width:${cur}%;background:var(--purple)"></div>
                <div style="width:${rem}%;height:100%;background:#c9c0ff"></div>
              </div>
              <div class="compare-current">${cur}%</div>
              <div class="compare-required">${req}%</div>
            </div>`;
        }).join('');

        if (canvas && window.Chart) {
          if (chart) chart.destroy();
          chart = new Chart(canvas, {
            type: 'bar',
            data: {
              labels: allItems.map((i) => i.skillName),
              datasets: [
                { label: 'Your current level', data: allItems.map((i) => levelToPercent(i.currentLevel)), backgroundColor: '#7154ef', borderRadius: 6 },
                { label: 'Required level', data: allItems.map((i) => levelToPercent(i.requiredLevel)), backgroundColor: '#d8d1ff', borderRadius: 6 }
              ]
            },
            options: {
              indexAxis: 'y',
              responsive: true,
              maintainAspectRatio: false,
              scales: { x: { min: 0, max: 100, ticks: { callback: (v) => `${v}%` } }, y: { grid: { display: false } } },
              plugins: { legend: { position: 'bottom' } }
            }
          });
        }

        const cov = Math.round(Number(gap.coverageScore || 0));
        const ring = document.getElementById('gap-readiness');
        if (ring) {
          ring.style.setProperty('--score', `${cov}%`);
          ring.querySelector('strong').textContent = `${cov}%`;
        }
        const summaryNote = document.getElementById('gap-summary-note');
        if (summaryNote) {
          summaryNote.textContent = `${gap.careerRoleName}: ${(gap.missingSkills || []).length} missing, ${(gap.skillsToImprove || []).length} weak, ${(gap.skillsMeetingRequirement || []).length} meeting requirement.`;
        }

        const missingEl = document.getElementById('missing-skills');
        const gapsToFocus = [...(gap.missingSkills || []), ...(gap.skillsToImprove || [])];
        if (missingEl) {
          missingEl.innerHTML = gapsToFocus.length
            ? gapsToFocus.map((item) => `
              <div class="py-2 border-bottom">
                <div class="d-flex justify-content-between"><strong class="small">${esc(item.skillName)}</strong><span class="badge-soft">${esc(item.status === 'MISSING' ? 'Missing' : 'Weak')}</span></div>
                <div class="small text-muted-custom">${esc(item.recommendation || '')}</div>
              </div>`).join('')
            : '<p class="small text-success mb-0">You meet all required skills for this role.</p>';
        }

        const histEl = document.getElementById('gap-history');
        const history = histRes?.data || [];
        if (histEl) {
          histEl.innerHTML = history.length
            ? history.slice(0, 5).map((h) => `<div class="d-flex justify-content-between py-1 border-bottom small"><span>${new Date(h.analyzedAt).toLocaleDateString()}</span><strong>${Math.round(Number(h.coverageScore))}%</strong></div>`).join('')
            : '<p class="small text-muted-custom mb-0">No previous snapshots.</p>';
        }
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    }

    roleSelect.addEventListener('change', loadGap);
    await loadGap();
  }

  async function initRecommendationsPage() {
    const milestonesRoot = document.getElementById('roadmap-milestones-list');
    if (!milestonesRoot) return;

    const roleSelect = document.getElementById('roadmap-role-select');
    const generateBtn = document.getElementById('generate-roadmap-btn');
    const resourcesRoot = document.getElementById('learning-resources-list');
    const resourcesBadge = document.getElementById('resources-count-badge');
    const rolesRoot = document.getElementById('suitable-roles-list');

    async function loadAll() {
      try {
        const [roadmapsRes, rolesRes, resourcesRes, profileRes] = await Promise.all([
          window.SkillSyncApi.get('/roadmaps'),
          window.SkillSyncApi.get('/career-roles'),
          window.SkillSyncApi.get('/resources'),
          window.SkillSyncApi.get('/profile').catch(() => null)
        ]);
        const roadmaps = roadmapsRes?.data || [];
        const roles = rolesRes?.data || [];
        const resources = resourcesRes?.data || [];
        const preferredRoleId = profileRes?.data?.preferredRoles?.[0]?.careerRoleId;

        if (roleSelect) {
          roleSelect.innerHTML = roles.map((r) => `<option value="${r.id}" ${r.id === preferredRoleId ? 'selected' : ''}>${esc(r.name)}</option>`).join('');
        }

        if (resourcesBadge) resourcesBadge.textContent = `${resources.length} resources`;
        if (resourcesRoot) {
          resourcesRoot.innerHTML = resources.length
            ? resources.map((r) => `
              <div class="resource-row">
                <a href="${esc(r.url)}" target="_blank" rel="noopener noreferrer">
                  <span class="icon-box"><i class="fa-solid fa-book-open"></i></span>
                  <span><strong class="small d-block">${esc(r.title)}</strong><span class="small text-muted-custom">${esc(r.provider)} · ${esc(r.difficulty || '')} · ${r.durationMinutes || 30} min</span></span>
                </a>
                <span class="badge-soft">${esc(r.resourceType || 'Guide')}</span>
              </div>`).join('')
            : '<p class="small text-muted-custom mb-0">No learning resources available.</p>';
        }

        const activeRoadmap = roadmaps[0];
        if (!activeRoadmap) {
          document.getElementById('roadmap-title').textContent = 'No roadmap generated yet';
          document.getElementById('roadmap-description').textContent = 'Select a target role above and click "Generate roadmap".';
          milestonesRoot.innerHTML = '<p class="small text-muted-custom mb-0">Generate a personalized roadmap to see prioritized milestones.</p>';
        } else {
          document.getElementById('roadmap-role-badge').textContent = `${activeRoadmap.careerRoleName} · ${activeRoadmap.status}`;
          document.getElementById('roadmap-title').textContent = activeRoadmap.title;
          document.getElementById('roadmap-description').textContent = activeRoadmap.description || '';
          const ms = activeRoadmap.milestones || [];
          const done = ms.filter((m) => m.status === 'COMPLETED').length;
          const pct = ms.length ? Math.round((done / ms.length) * 100) : 0;
          const bar = document.querySelector('[data-roadmap-progress]');
          const pctLabel = document.getElementById('roadmap-percent-label');
          const countLabel = document.querySelector('[data-roadmap-count]');
          if (bar) bar.style.width = `${pct}%`;
          if (pctLabel) pctLabel.textContent = `${pct}%`;
          if (countLabel) countLabel.textContent = `${done} of ${ms.length} milestones complete`;

          milestonesRoot.innerHTML = ms.map((m) => {
            const checked = m.status === 'COMPLETED';
            return `
              <label class="activity-item roadmap-step">
                <input class="form-check-input mt-1" type="checkbox" data-roadmap-id="${activeRoadmap.id}" data-milestone-id="${m.id}" ${checked ? 'checked' : ''}>
                <span class="step-number">${m.sequence}</span>
                <span><strong class="small d-block">${esc(m.title)}</strong><span class="small text-muted-custom">${esc(m.skillName)} · Week ${m.targetWeeks || m.sequence} · ${esc(m.status)}</span></span>
              </label>`;
          }).join('');

          milestonesRoot.querySelectorAll('[data-milestone-id]').forEach((cb) => {
            cb.addEventListener('change', async () => {
              try {
                await window.SkillSyncApi.patch(`/roadmaps/${cb.dataset.roadmapId}/milestones/${cb.dataset.milestoneId}`, {
                  completed: cb.checked
                });
                window.showToast?.('Roadmap milestone updated in MySQL.', 'success');
                await loadAll();
              } catch (err) {
                window.showToast?.(err.message, 'danger');
              }
            });
          });
        }

        if (rolesRoot) {
          rolesRoot.innerHTML = roles.slice(0, 4).map((r) => `
            <div class="d-flex justify-content-between align-items-center py-2 border-bottom small">
              <div><strong>${esc(r.name)}</strong><div class="text-muted-custom">${(r.requiredSkills || []).slice(0, 3).map((s) => esc(s.skillName)).join(', ')}</div></div>
              <a href="skill-gap.html?roleId=${r.id}" class="btn btn-sm btn-outline-primary">Analyze</a>
            </div>`).join('');
        }
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    }

    generateBtn?.addEventListener('click', async () => {
      if (!roleSelect?.value) return;
      generateBtn.disabled = true;
      try {
        await window.SkillSyncApi.post('/roadmaps', { careerRoleId: Number(roleSelect.value) });
        window.showToast?.('Personalized roadmap generated!', 'success');
        await loadAll();
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      } finally {
        generateBtn.disabled = false;
      }
    });

    await loadAll();
  }

  async function initReadinessPage() {
    const ring = document.getElementById('readiness-ring');
    if (!ring) return;

    try {
      const [readRes, progRes, assessRes, profileRes] = await Promise.all([
        window.SkillSyncApi.get('/readiness'),
        window.SkillSyncApi.get('/progress'),
        window.SkillSyncApi.get('/assessments/results').catch(() => ({ data: [] })),
        window.SkillSyncApi.get('/profile').catch(() => null)
      ]);
      const r = readRes?.data || {};
      const p = progRes?.data || {};
      const results = assessRes?.data || [];

      const score = Math.round(Number(r.readinessScore ?? 0));
      ring.style.setProperty('--score', `${score}%`);
      document.getElementById('readiness-score-value').textContent = `${score}%`;
      document.getElementById('readiness-band-label').textContent = r.readinessBand || 'FOUNDATION';
      document.getElementById('readiness-role-badge').textContent = r.primaryCareerRole ? `Target: ${r.primaryCareerRole}` : 'No target role selected';
      document.getElementById('readiness-interpretation').textContent = r.interpretation || '';

      const aptitude = results.filter((x) => String(x.assessmentTitle || '').toLowerCase().includes('aptitude'));
      const technical = results.filter((x) => !String(x.assessmentTitle || '').toLowerCase().includes('aptitude'));
      const avg = (arr) => arr.length ? Math.round(arr.reduce((s, x) => s + x.scorePercent, 0) / arr.length) : 0;

      const areas = [
        { label: 'Profile completion (25% weight)', val: Math.round(Number(r.profileCompletionPercent ?? 0)) },
        { label: 'Target-role skill coverage (50% weight)', val: Math.round(Number(r.skillCoverageScore ?? 0)) },
        { label: 'Overall assessment average (15% weight)', val: Math.round(Number(r.averageAssessmentScore ?? 0)) },
        { label: 'Roadmap milestone completion (10% weight)', val: Math.round(Number(r.roadmapCompletionPercent ?? 0)) },
        { label: `Technical assessments (${technical.length} taken)`, val: avg(technical) },
        { label: `Aptitude assessments (${aptitude.length} taken)`, val: avg(aptitude) }
      ];
      document.getElementById('readiness-areas').innerHTML = areas.map((a) => `
        <div class="skill-row"><span class="skill-name">${esc(a.label)}</span><div class="progress"><div class="progress-bar" style="width:${a.val}%"></div></div><span class="skill-score">${a.val}%</span></div>
      `).join('');

      const focusRoot = document.getElementById('readiness-focus-list');
      const primaryRoleId = profileRes?.data?.preferredRoles?.[0]?.careerRoleId;
      if (primaryRoleId) {
        const gapRes = await window.SkillSyncApi.get(`/skill-gap/${primaryRoleId}`).catch(() => null);
        const gap = gapRes?.data;
        const focus = [...(gap?.missingSkills || []), ...(gap?.skillsToImprove || [])];
        focusRoot.innerHTML = focus.length
          ? focus.slice(0, 6).map((item) => `
            <div class="activity-item">
              <span class="activity-dot"><i class="fa-solid fa-bullseye"></i></span>
              <div class="flex-grow-1"><strong class="small d-block">${esc(item.skillName)}</strong><span class="small text-muted-custom">${esc(item.recommendation || '')}</span></div>
              <span class="badge-soft">${esc(item.status === 'MISSING' ? 'Missing' : 'Weak')}</span>
            </div>`).join('')
          : '<p class="small text-success mb-0">All target role skill requirements are currently met!</p>';
      } else {
        focusRoot.innerHTML = '<p class="small text-muted-custom mb-0">Select a primary target role in <a href="profile.html" class="text-purple">My profile</a> to see missing skills.</p>';
      }
    } catch (err) {
      window.showToast?.(err.message, 'danger');
    }
  }

  async function initProfilePage() {
    const nameInput = document.getElementById('profile-name');
    if (!nameInput) return;

    const editButton = document.querySelector('[data-edit-profile]');
    const targetRoleSelect = document.getElementById('profile-target-role');
    const skillSelect = document.getElementById('add-skill-select');
    const skillLevelSelect = document.getElementById('add-skill-level');
    const skillForm = document.getElementById('profile-skill-form');
    const skillsListRoot = document.getElementById('profile-skills-list');

    async function loadProfile() {
      try {
        const [profRes, rolesRes, catalogRes, mySkillsRes, progRes, readRes] = await Promise.all([
          window.SkillSyncApi.get('/profile'),
          window.SkillSyncApi.get('/career-roles'),
          window.SkillSyncApi.get('/skills'),
          window.SkillSyncApi.get('/profile/skills'),
          window.SkillSyncApi.get('/progress').catch(() => ({ data: {} })),
          window.SkillSyncApi.get('/readiness').catch(() => ({ data: {} }))
        ]);
        const p = profRes?.data || {};
        const roles = rolesRes?.data || [];
        const catalog = catalogRes?.data || [];
        const mySkills = mySkillsRes?.data || [];
        const prog = progRes?.data || {};
        const read = readRes?.data || {};

        document.getElementById('profile-card-name').textContent = p.fullName || 'Student';
        document.getElementById('profile-card-meta').textContent = `${p.department || 'Department not set'} · ${p.graduationYear || 'Year not set'}`;
        document.getElementById('profile-completion-badge').innerHTML = `<i class="fa-solid fa-star"></i> ${p.profileCompletionPercent ?? 0}% complete`;
        document.getElementById('profile-stat-skills').textContent = String(mySkills.length);
        document.getElementById('profile-stat-assessments').textContent = String(prog.assessmentsCompleted ?? 0);
        document.getElementById('profile-stat-readiness').textContent = `${Math.round(Number(read.readinessScore ?? 0))}%`;

        nameInput.value = p.fullName || '';
        document.getElementById('profile-email').value = p.email || '';
        document.getElementById('profile-phone').value = p.phoneNumber || '';
        document.getElementById('profile-objective').value = p.careerObjective || '';
        document.getElementById('profile-linkedin').value = p.linkedinUrl || '';
        document.getElementById('profile-github').value = p.githubUrl || '';
        document.getElementById('profile-portfolio').value = p.portfolioUrl || '';
        document.getElementById('profile-college').value = p.college || '';
        document.getElementById('profile-degree').value = p.degree || '';
        document.getElementById('profile-department').value = p.department || '';
        document.getElementById('profile-graduation').value = p.graduationYear || '';
        document.getElementById('profile-cgpa').value = p.cgpa ?? '';
        document.getElementById('profile-interests-input').value = (p.technicalInterests || []).join(', ');
        document.getElementById('profile-interests-badges').innerHTML = (p.technicalInterests || []).map((t) => `<span class="badge-soft">${esc(t)}</span>`).join('');

        const currentRoleId = p.preferredRoles?.[0]?.careerRoleId;
        targetRoleSelect.innerHTML = '<option value="">None selected</option>' + roles.map((r) => `<option value="${r.id}" ${r.id === currentRoleId ? 'selected' : ''}>${esc(r.name)}</option>`).join('');

        skillSelect.innerHTML = catalog.map((s) => `<option value="${s.id}">${esc(s.name)} (${esc(s.category)})</option>`).join('');
        skillsListRoot.innerHTML = mySkills.length
          ? mySkills.map((s) => {
              const lvl = s.effectiveLevel || s.selfReportedLevel || s.assessedLevel;
              const pct = levelToPercent(lvl);
              return `
                <div class="col-md-6">
                  <div class="d-flex justify-content-between align-items-center small mb-1">
                    <span><strong>${esc(s.skillName)}</strong> · ${esc(LEVEL_LABEL[lvl] || lvl)}</span>
                    <button type="button" class="btn btn-link btn-sm text-danger p-0" data-remove-skill="${s.skillId}">Remove</button>
                  </div>
                  <div class="progress"><div class="progress-bar" style="width:${pct}%"></div></div>
                </div>`;
            }).join('')
          : '<p class="small text-muted-custom mb-0">No skills added yet. Add your skills above.</p>';

        skillsListRoot.querySelectorAll('[data-remove-skill]').forEach((btn) => {
          btn.addEventListener('click', async () => {
            try {
              await window.SkillSyncApi.delete(`/profile/skills/${btn.dataset.removeSkill}`);
              window.showToast?.('Skill removed.', 'success');
              await loadProfile();
            } catch (err) {
              window.showToast?.(err.message, 'danger');
            }
          });
        });
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    }

    editButton?.addEventListener('click', async () => {
      const fields = document.querySelectorAll('[data-profile-field]');
      const editing = editButton.dataset.editing !== 'true';
      if (!editing) {
        const interests = document.getElementById('profile-interests-input').value
          .split(',').map((s) => s.trim()).filter(Boolean);
        const gradRaw = document.getElementById('profile-graduation').value.trim();
        const cgpaRaw = document.getElementById('profile-cgpa').value.trim();
        const roleVal = targetRoleSelect.value;
        try {
          await window.SkillSyncApi.put('/profile', {
            fullName: nameInput.value.trim(),
            phoneNumber: document.getElementById('profile-phone').value.trim() || null,
            college: document.getElementById('profile-college').value.trim() || null,
            degree: document.getElementById('profile-degree').value.trim() || null,
            department: document.getElementById('profile-department').value.trim() || null,
            graduationYear: gradRaw ? Number(gradRaw) : null,
            cgpa: cgpaRaw ? Number(cgpaRaw) : null,
            careerObjective: document.getElementById('profile-objective').value.trim() || null,
            technicalInterests: interests,
            linkedinUrl: document.getElementById('profile-linkedin').value.trim() || null,
            githubUrl: document.getElementById('profile-github').value.trim() || null,
            portfolioUrl: document.getElementById('profile-portfolio').value.trim() || null,
            profilePhotoUrl: null,
            preferredRoleIds: roleVal ? [Number(roleVal)] : []
          });
          window.showToast?.('Profile saved to MySQL.', 'success');
          await loadProfile();
        } catch (err) {
          window.showToast?.(err.message, 'danger');
          return;
        }
      }
      fields.forEach((field) => {
        field.disabled = !editing;
        field.classList.toggle('bg-light', !editing);
      });
      editButton.dataset.editing = String(editing);
      editButton.innerHTML = editing ? '<i class="fa-solid fa-check me-2"></i>Save changes' : '<i class="fa-solid fa-pen me-2"></i>Edit profile';
    });

    skillForm?.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!skillSelect.value) return;
      try {
        await window.SkillSyncApi.put(`/profile/skills/${skillSelect.value}`, {
          selfReportedLevel: skillLevelSelect.value
        });
        window.showToast?.('Skill saved to MySQL.', 'success');
        await loadProfile();
      } catch (err) {
        window.showToast?.(err.message, 'danger');
      }
    });

    await loadProfile();
  }

  async function initAdminPage() {
    const root = document.getElementById('admin-analytics-root');
    if (!root) return;
    const statsGrid = document.getElementById('admin-stats-grid');
    const tbody = document.getElementById('admin-students-tbody');
    const searchInput = document.getElementById('admin-student-search');
    const searchBtn = document.getElementById('admin-search-btn');

    async function loadStudents(query) {
      const q = query ? `?search=${encodeURIComponent(query)}` : '';
      const res = await window.SkillSyncApi.get(`/admin/students${q}`);
      const rows = res?.data?.content || [];
      tbody.innerHTML = rows.length
        ? rows.map((s) => `<tr><td>${esc(s.fullName)}</td><td>${esc(s.email)}</td><td>${esc(s.college || '—')}</td><td>${esc(s.department || '—')}</td><td>${esc(s.targetRole || '—')}</td><td>${s.createdAt ? new Date(s.createdAt).toLocaleDateString() : '—'}</td></tr>`).join('')
        : '<tr><td colspan="6" class="text-muted-custom small">No matching students found.</td></tr>';
    }

    try {
      const dash = await window.SkillSyncApi.get('/dashboard/admin');
      const d = dash?.data || {};
      const cards = [
        ['Students', d.students ?? 0, 'fa-users'],
        ['Active skills', d.skills ?? 0, 'fa-wand-magic-sparkles'],
        ['Career roles', d.careerRoles ?? 0, 'fa-briefcase'],
        ['Assessments', d.assessments ?? 0, 'fa-clipboard-check']
      ];
      statsGrid.innerHTML = cards.map(([label, val, icon]) => `
        <div class="col-6 col-xl-3"><article class="stat-card card-surface"><div class="stat-head"><span class="icon-box"><i class="fa-solid ${icon}"></i></span></div><div class="stat-value">${val}</div><div class="stat-note">${label}</div></article></div>
      `).join('');
      await loadStudents('');
    } catch (err) {
      root.innerHTML = `<div class="alert alert-warning">${esc(err.message || 'Admin access required.')}</div>`;
    }

    searchBtn?.addEventListener('click', () => loadStudents(searchInput.value.trim()));
  }

  function runAll() {
    initDashboardPage();
    initJobRolesPage();
    initAssessmentsPage();
    initSkillGapPage();
    initRecommendationsPage();
    initReadinessPage();
    initProfilePage();
    initAdminPage();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', runAll);
  else runAll();
})();
