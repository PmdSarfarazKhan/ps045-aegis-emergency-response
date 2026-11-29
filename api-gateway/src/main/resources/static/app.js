(() => {
  'use strict';

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const state = { token: sessionStorage.getItem('aegis.jwt') || '', user: null, incidents: [], resources: [], responses: [], services: [], editingIncident: null, editingResource: null, toastTimer: null, loading: false, lastFailureCount: 0 };
  const severityRank = { CRITICAL: 0, HIGH: 1, MEDIUM: 2, LOW: 3 };
  const apiBase = '';

  function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch]);
  }
  function decodeJwt(token) {
    try {
      const encoded = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      return JSON.parse(decodeURIComponent(atob(encoded).split('').map(ch => `%${ch.charCodeAt(0).toString(16).padStart(2, '0')}`).join('')));
    } catch { return null; }
  }
  function setMessage(element, message, error = false) {
    if (!element) return;
    element.textContent = message || '';
    element.classList.toggle('error', Boolean(error));
  }
  function notify(message, error = false) {
    const toast = $('#toast');
    toast.textContent = message;
    toast.classList.toggle('error', error);
    toast.classList.add('show');
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => toast.classList.remove('show'), 4200);
  }
  async function api(path, options = {}) {
    const headers = new Headers(options.headers || {});
    if (state.token) headers.set('Authorization', `Bearer ${state.token}`);
    if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json');
    const response = await fetch(`${apiBase}${path}`, { ...options, headers });
    if (response.status === 204) return null;
    const type = response.headers.get('content-type') || '';
    const body = type.includes('json') ? await response.json() : await response.text();
    if (!response.ok) {
      if (response.status === 401 && state.token) signOut(false);
      const detail = typeof body === 'string' ? body : (body.message || body.detail || body.error || JSON.stringify(body));
      throw new Error(detail || `Request failed (${response.status})`);
    }
    return body;
  }
  function applySession(token, user) {
    state.token = token;
    sessionStorage.setItem('aegis.jwt', token);
    const claims = decodeJwt(token) || {};
    state.user = { username: user?.username || claims.sub || 'Responder', role: user?.role || claims.role || 'RESPONDER', exp: claims.exp || 0 };
    $('#auth-screen').classList.add('hidden');
    $('#app-shell').classList.remove('hidden');
    $('#user-name').textContent = state.user.username;
    $('#greeting-name').textContent = state.user.username;
    $('#user-role').textContent = state.user.role;
    $('#sidebar-role').textContent = `${state.user.role} · signed in`;
    $('#user-initials').textContent = state.user.username.slice(0, 2).toUpperCase();
    $$('.official-only').forEach(el => el.classList.toggle('hidden', state.user.role !== 'OFFICIAL'));
    updateTokenPreview();
    loadAll();
  }
  function signOut(show = true, message = 'You are signed out.') {
    state.token = '';
    state.user = null;
    state.incidents = []; state.resources = []; state.responses = []; state.services = [];
    sessionStorage.removeItem('aegis.jwt');
    $('#app-shell').classList.add('hidden');
    $('#auth-screen').classList.remove('hidden');
    updateTokenPreview();
    if (show) setMessage($('#auth-message'), message);
  }
  function updateTokenPreview(reveal = false) {
    const token = state.token;
    $('#token-preview').textContent = reveal ? token : (token ? `${token.slice(0, 17)}••••••••••••••••••••` : 'No active token');
    $('#toggle-token').setAttribute('aria-label', reveal ? 'Hide token' : 'Reveal token');
    const remaining = Math.max(0, (state.user?.exp || 0) - Math.floor(Date.now() / 1000));
    $('#token-expiry').textContent = remaining ? `Expires in ${Math.ceil(remaining / 60)} min` : 'Token expiry unavailable';
  }
  async function loadAll() {
    if (state.loading || !state.token) return;
    state.loading = true;
    const refreshButton = $('#refresh-button');
    refreshButton.disabled = true;
    refreshButton.classList.add('is-loading');
    $('#gateway-indicator').innerHTML = '<span class="pulse-dot"></span><span>Refreshing operations</span>';
    try {
      const results = await Promise.allSettled([
        api('/api/incidents'), api('/api/resources'), api('/api/responses'), api('/api/system/services')
      ]);
      if (!state.token) return;
      const [incidents, resources, responses, services] = results;
      if (incidents.status === 'fulfilled') state.incidents = Array.isArray(incidents.value) ? incidents.value : [];
      if (resources.status === 'fulfilled') state.resources = Array.isArray(resources.value) ? resources.value : [];
      if (responses.status === 'fulfilled') state.responses = Array.isArray(responses.value) ? responses.value : [];
      if (services.status === 'fulfilled') state.services = Array.isArray(services.value) ? services.value : [];
      const failed = results.filter(item => item.status === 'rejected');
      const warning = $('#load-warning');
      warning.classList.toggle('hidden', failed.length === 0);
      $('#load-warning-text').textContent = failed.length
        ? `${failed.length} data source${failed.length === 1 ? '' : 's'} could not refresh. Previously loaded data is still shown.`
        : 'All data sources are responding.';
      $('#gateway-indicator').classList.toggle('offline', failed.length > 0);
      $('#gateway-indicator').innerHTML = failed.length
        ? `<span class="pulse-dot status-down"></span><span>${failed.length} of 4 data sources unavailable</span>`
        : '<span class="pulse-dot"></span><span>Gateway connected · 4 APIs</span>';
      renderAll();
      refreshButton.title = `Refresh data · Last updated ${new Intl.DateTimeFormat(undefined, { timeStyle: 'short' }).format(new Date())}`;
      if (failed.length && !state.lastFailureCount) notify('Some operational data could not refresh. Check the connection status.', true);
      state.lastFailureCount = failed.length;
    } finally {
      state.loading = false;
      refreshButton.disabled = false;
      refreshButton.classList.remove('is-loading');
    }
  }
  function renderAll() {
    renderMetrics(); renderIncidents(); renderResources(); renderResponses(); renderServices(); fillDispatchOptions();
    $('#footer-clock').textContent = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date());
  }
  function renderMetrics() {
    const open = state.incidents.filter(x => !['RESOLVED', 'CLOSED'].includes(x.status));
    const critical = open.filter(x => ['CRITICAL', 'HIGH'].includes(x.severity)).length;
    const available = state.resources.reduce((sum, item) => sum + (item.active ? item.availableQuantity : 0), 0);
    const active = state.responses.filter(x => !['COMPLETED', 'CANCELLED'].includes(x.status)).length;
    const online = state.services.reduce((sum, item) => sum + (item.status === 'UP' ? Number(item.instanceCount) || 0 : 0), 0);
    const onlineTypes = state.services.filter(item => item.serviceId !== 'discovery-server' && item.status === 'UP' && (Number(item.instanceCount) || 0) > 0).length;
    $('#metric-open').textContent = open.length;
    $('#metric-critical').textContent = `${critical} high or critical priority`;
    $('#metric-assets').textContent = available;
    $('#metric-assets-foot').textContent = `${state.resources.filter(x => x.active).length} active resource types`;
    $('#metric-active').textContent = active;
    $('#metric-active-foot').textContent = `${state.responses.length} total dispatch records`;
    $('#metric-services').textContent = online;
    $('#metric-services-foot').textContent = `${onlineTypes} application service types in Eureka`;
    $('#incident-nav-count').textContent = state.incidents.length;
    $('#response-nav-count').textContent = active;
    const priority = state.incidents.filter(x => !['RESOLVED', 'CLOSED'].includes(x.status))
      .sort((a, b) => (severityRank[a.severity] ?? 9) - (severityRank[b.severity] ?? 9) || (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0)).slice(0, 5);
    $('#priority-incidents').innerHTML = priority.length ? priority.map(item => `
      <div class="priority-row"><span class="severity-mark severity-${escapeHtml(item.severity.toLowerCase())}"></span><div class="priority-copy"><strong>${escapeHtml(item.title)}</strong><small>${escapeHtml(item.location)} · ${escapeHtml(item.category)}</small></div><span class="badge badge-${escapeHtml(item.status.toLowerCase())}">${escapeHtml(item.status.replaceAll('_', ' '))}</span></div>`).join('') : '<div class="empty-state">No open incidents need dispatch.</div>';
    const recent = [...state.responses].filter(x => !['COMPLETED', 'CANCELLED'].includes(x.status))
      .sort((a, b) => (Date.parse(b.createdAt) || Number(b.id) || 0) - (Date.parse(a.createdAt) || Number(a.id) || 0)).slice(0, 4);
    $('#overview-responses').innerHTML = recent.length ? recent.map(item => `<div class="response-mini"><span class="response-mini-id">#${item.id}</span><div><strong>${escapeHtml(item.responderName)}</strong><small>Incident #${item.incidentId} · ${item.quantity} unit(s)</small></div><span class="badge badge-${escapeHtml(item.status.toLowerCase())}">${escapeHtml(item.status.replaceAll('_', ' '))}</span></div>`).join('') : '<div class="empty-state">No active field responses.</div>';
  }
  function renderIncidents() {
    const filter = $('#incident-filter').value;
    const severity = $('#severity-filter').value;
    const query = $('#incident-search').value.trim().toLocaleLowerCase();
    const rows = state.incidents.filter(item => (filter === 'ALL' || item.status === filter)
      && (severity === 'ALL' || item.severity === severity)
      && (!query || [item.title, item.description, item.category, item.location, item.reporterName].some(value => String(value || '').toLocaleLowerCase().includes(query))))
      .sort((a, b) => (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0));
    $('#incident-table-count').textContent = `${rows.length} of ${state.incidents.length} record${state.incidents.length === 1 ? '' : 's'}`;
    $('#clear-incident-filters').classList.toggle('hidden', !query && filter === 'ALL' && severity === 'ALL');
    $('#incident-rows').innerHTML = rows.length ? rows.map(item => `<tr>
      <td><strong>${escapeHtml(item.title)}</strong><small class="table-sub">#${item.id} · ${escapeHtml(item.category)}</small></td>
      <td><span class="badge badge-${escapeHtml(item.severity.toLowerCase())}">${escapeHtml(item.severity)}</span></td>
      <td>${escapeHtml(item.location)}</td><td>${escapeHtml(formatDate(item.createdAt))}</td>
      <td><span class="badge badge-${escapeHtml(item.status.toLowerCase())}">${escapeHtml(item.status.replaceAll('_', ' '))}</span></td>
      <td class="row-actions">${state.user?.role === 'OFFICIAL' ? `<button class="small-action" data-edit-incident="${item.id}" type="button">Edit</button><button class="small-action danger-action" data-delete-incident="${item.id}" type="button">Delete</button>` : ''}${item.status === 'REPORTED' ? `<button class="small-action" data-confirm-incident="${item.id}" type="button">Confirm</button>` : ''}</td></tr>`).join('') : '<tr><td colspan="6" class="empty-state">No incidents match this filter.</td></tr>';
  }
  function renderResources() {
    const active = state.resources.filter(x => x.active);
    const total = active.reduce((sum, item) => sum + item.totalQuantity, 0);
    const available = active.reduce((sum, item) => sum + item.availableQuantity, 0);
    $('#resource-summary').innerHTML = `<div class="resource-summary-card"><small>ACTIVE ASSET TYPES</small><strong>${active.length}</strong></div><div class="resource-summary-card"><small>TOTAL UNITS</small><strong>${total}</strong></div><div class="resource-summary-card"><small>AVAILABLE UNITS</small><strong>${available}</strong></div><div class="resource-summary-card"><small>ALLOCATED UNITS</small><strong>${total - available}</strong></div>`;
    $('#resource-table-count').textContent = `${state.resources.length} record${state.resources.length === 1 ? '' : 's'}`;
    $('#resource-rows').innerHTML = state.resources.length ? state.resources.map(item => `<tr>
      <td><strong>${escapeHtml(item.name)}</strong><small class="table-sub">${escapeHtml(item.description || 'No description')}</small></td>
      <td><span class="badge badge-neutral">${escapeHtml(item.category.replaceAll('_', ' '))}</span></td><td>${escapeHtml(item.deploymentZone)}</td>
      <td><div class="availability"><strong>${item.availableQuantity}</strong><span>of ${item.totalQuantity} available</span><div class="availability-track"><i style="width:${item.totalQuantity ? Math.max(0, Math.min(100, item.availableQuantity / item.totalQuantity * 100)) : 0}%"></i></div></div></td>
      <td class="row-actions">${state.user?.role === 'OFFICIAL' ? `<button class="small-action" data-edit-resource="${item.id}" type="button">Edit</button><button class="small-action danger-action" data-delete-resource="${item.id}" type="button">Delete</button>` : ''}</td></tr>`).join('') : '<tr><td colspan="5" class="empty-state">No rescue resources have been added.</td></tr>';
  }
  function renderResponses() {
    const filterValue = $('#response-filter').value.trim();
    const rows = state.responses.filter(item => !filterValue || String(item.incidentId) === filterValue).sort((a, b) => b.id - a.id);
    $('#response-table-count').textContent = `${rows.length} record${rows.length === 1 ? '' : 's'}`;
    $('#response-rows').innerHTML = rows.length ? rows.map(item => {
      const next = { DISPATCHED: 'EN_ROUTE', EN_ROUTE: 'ON_SCENE', ON_SCENE: 'COMPLETED' }[item.status];
      return `<tr><td><strong>#${item.id}</strong><small class="table-sub">${escapeHtml(formatDate(item.createdAt))}</small></td><td>#${item.incidentId}</td><td>#${item.resourceId}</td><td>${escapeHtml(item.responderName)}</td><td>${item.quantity}</td><td><span class="badge badge-${escapeHtml(item.status.toLowerCase())}">${escapeHtml(item.status.replaceAll('_', ' '))}</span></td><td class="row-actions">${next ? `<button class="small-action" data-response-status="${item.id}" data-next-status="${next}" type="button">${next.replaceAll('_', ' ')}</button>` : ''}${!['COMPLETED', 'CANCELLED'].includes(item.status) ? `<button class="small-action danger-action" data-response-status="${item.id}" data-next-status="CANCELLED" type="button">Cancel</button>` : ''}</td></tr>`;
    }).join('') : '<tr><td colspan="7" class="empty-state">No response records match this filter.</td></tr>';
  }
  function renderServices() {
    const labels = { 'discovery-server': 'Eureka registry', 'auth-service': 'Authentication', 'incident-service': 'Incident service', 'resource-service': 'Rescue inventory', 'response-service': 'Response workflow', 'api-gateway': 'API Gateway' };
    $('#service-grid').innerHTML = state.services.map(item => {
      const count = Math.max(0, Number(item.instanceCount) || 0);
      const registryNode = item.serviceId === 'discovery-server';
      const up = registryNode || (item.status === 'UP' && count > 0);
      const marker = registryNode ? 'status-registry' : (up ? '' : 'status-down');
      const value = registryNode ? 'Registry node' : (up ? `${count} ${count === 1 ? 'instance' : 'instances'}` : 'Unavailable');
      return `<div class="service-row"><span class="pulse-dot ${marker}"></span><span><strong>${escapeHtml(labels[item.serviceId] || item.serviceId)}</strong><small>${escapeHtml(item.serviceId)}</small></span><b>${value}</b></div>`;
    }).join('') || '<div class="empty-state">No service instances are currently visible in Eureka.</div>';
  }
  function fillDispatchOptions() {
    const open = state.incidents.filter(x => !['RESOLVED', 'CLOSED'].includes(x.status));
    const resources = state.resources.filter(x => x.active && x.availableQuantity > 0);
    const selectedIncident = $('#dispatch-incident').value;
    const selectedResource = $('#dispatch-resource').value;
    $('#dispatch-incident').innerHTML = '<option value="">Choose an open incident</option>' + open.map(x => `<option value="${x.id}">#${x.id} · ${escapeHtml(x.title)} (${escapeHtml(x.severity)})</option>`).join('');
    $('#dispatch-resource').innerHTML = '<option value="">Choose available stock</option>' + resources.map(x => `<option value="${x.id}">#${x.id} · ${escapeHtml(x.name)} (${x.availableQuantity} available)</option>`).join('');
    if (open.some(x => String(x.id) === selectedIncident)) $('#dispatch-incident').value = selectedIncident;
    if (resources.some(x => String(x.id) === selectedResource)) $('#dispatch-resource').value = selectedResource;
  }
  function formatDate(value) {
    if (!value) return '—';
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? '—' : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date);
  }
  function showView(name) {
    $$('.page').forEach(page => page.classList.toggle('active', page.id === `page-${name}`));
    $$('.nav-button[data-view]').forEach(button => button.classList.toggle('active', button.dataset.view === name));
    const title = { overview: 'Overview', incidents: 'Incidents', resources: 'Rescue assets', responses: 'Field responses' }[name] || 'Overview';
    $('#page-breadcrumb').textContent = title;
  }
  function fillIncidentForm(item = null) {
    const form = $('#incident-form');
    state.editingIncident = item?.id || null;
    $('#incident-dialog-title').textContent = item ? 'Edit incident' : 'Report an incident';
    const fields = ['title', 'description', 'category', 'location', 'severity', 'reporterName'];
    fields.forEach(field => { form.elements[field].value = item?.[field] ?? (field === 'severity' ? 'HIGH' : ''); });
    $('#incident-dialog').showModal();
  }
  function fillResourceForm(item = null) {
    const form = $('#resource-form');
    state.editingResource = item?.id || null;
    $('#resource-dialog-title').textContent = item ? 'Edit rescue resource' : 'Add rescue resource';
    ['name', 'category', 'deploymentZone', 'description', 'totalQuantity'].forEach(field => { form.elements[field].value = item?.[field] ?? (field === 'totalQuantity' ? 1 : (field === 'category' ? 'RESCUE_BOAT' : '')); });
    $('#resource-dialog').showModal();
  }

  $('#login-form').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setMessage($('#auth-message'), 'Signing in…');
    try {
      const result = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username: form.get('username'), password: form.get('password') }) });
      applySession(result.accessToken, result.user);
      event.currentTarget.reset();
      setMessage($('#auth-message'), '');
    } catch (error) { setMessage($('#auth-message'), error.message, true); }
  });
  $('#register-form').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setMessage($('#auth-message'), 'Creating responder account…');
    try {
      await api('/api/auth/register', { method: 'POST', body: JSON.stringify({ username: form.get('username'), password: form.get('password') }) });
      $('#login-form').elements.username.value = form.get('username');
      $('#auth-mode-toggle').click();
      event.currentTarget.reset();
      setMessage($('#auth-message'), 'Responder account created. Sign in to continue.');
    } catch (error) { setMessage($('#auth-message'), error.message, true); }
  });
  $('#auth-mode-toggle').addEventListener('click', () => {
    const registering = $('#register-form').classList.toggle('hidden') === false;
    $('#login-form').classList.toggle('hidden', registering);
    $('#auth-title').textContent = registering ? 'Join the response team' : 'Welcome back';
    $('#auth-subtitle').textContent = registering ? 'Create a responder account to report incidents and track field activity.' : 'Sign in with your emergency operations account.';
    $('#auth-mode-toggle').textContent = registering ? 'Back to sign in' : 'Create a responder account';
    setMessage($('#auth-message'), '');
  });
  $('#logout-button').addEventListener('click', () => signOut());
  $('#refresh-button').addEventListener('click', loadAll);
  $('#retry-load').addEventListener('click', loadAll);
  $('#toggle-token').addEventListener('click', event => updateTokenPreview(event.currentTarget.getAttribute('aria-label') === 'Reveal token'));
  $('#copy-token').addEventListener('click', async () => {
    try { await navigator.clipboard.writeText(state.token); notify('JWT copied to clipboard. Keep it private.'); }
    catch { notify('Clipboard access is unavailable in this browser context.', true); }
  });
  $$('.nav-button[data-view]').forEach(button => button.addEventListener('click', () => showView(button.dataset.view)));
  $$('[data-go-view]').forEach(button => button.addEventListener('click', () => showView(button.dataset.goView)));
  $$('[data-open-incident]').forEach(button => button.addEventListener('click', () => fillIncidentForm()));
  $('#new-resource-button').addEventListener('click', () => fillResourceForm());
  $$('[data-close-dialog]').forEach(button => button.addEventListener('click', () => button.closest('dialog').close()));
  $('#incident-filter').addEventListener('change', renderIncidents);
  $('#severity-filter').addEventListener('change', renderIncidents);
  $('#incident-search').addEventListener('input', renderIncidents);
  $('#clear-incident-filters').addEventListener('click', () => {
    $('#incident-search').value = '';
    $('#incident-filter').value = 'ALL';
    $('#severity-filter').value = 'ALL';
    renderIncidents();
    $('#incident-search').focus();
  });
  $('#response-filter').addEventListener('input', renderResponses);

  $('#incident-form').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = Object.fromEntries(['title', 'description', 'category', 'location', 'severity', 'reporterName'].map(key => [key, form.get(key)]));
    try {
      await api(state.editingIncident ? `/api/incidents/${state.editingIncident}` : '/api/incidents', { method: state.editingIncident ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      $('#incident-dialog').close(); notify(state.editingIncident ? 'Incident updated.' : 'Incident reported.'); await loadAll();
    } catch (error) { notify(error.message, true); }
  });
  $('#resource-form').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = { name: form.get('name'), category: form.get('category'), description: form.get('description'), deploymentZone: form.get('deploymentZone'), totalQuantity: Number(form.get('totalQuantity')) };
    try {
      await api(state.editingResource ? `/api/resources/${state.editingResource}` : '/api/resources', { method: state.editingResource ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      $('#resource-dialog').close(); notify(state.editingResource ? 'Resource updated.' : 'Resource added.'); await loadAll();
    } catch (error) { notify(error.message, true); }
  });
  $('#dispatch-form').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = { incidentId: Number(form.get('incidentId')), resourceId: Number(form.get('resourceId')), quantity: Number(form.get('quantity')), responderName: form.get('responderName') };
    try {
      await api('/api/responses', { method: 'POST', body: JSON.stringify(payload) });
      event.currentTarget.reset(); notify('Dispatch created. Inventory and incident status updated.'); await loadAll(); showView('responses');
    } catch (error) { notify(error.message, true); }
  });
  document.addEventListener('click', async event => {
    const button = event.target.closest('button');
    if (!button) return;
    try {
      if (button.dataset.editIncident) fillIncidentForm(state.incidents.find(x => x.id === Number(button.dataset.editIncident)));
      else if (button.dataset.deleteIncident && confirm('Delete this incident record?')) { await api(`/api/incidents/${button.dataset.deleteIncident}`, { method: 'DELETE' }); notify('Incident deleted.'); await loadAll(); }
      else if (button.dataset.confirmIncident) { await api(`/api/incidents/${button.dataset.confirmIncident}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'CONFIRMED' }) }); notify('Incident confirmed.'); await loadAll(); }
      else if (button.dataset.editResource) fillResourceForm(state.resources.find(x => x.id === Number(button.dataset.editResource)));
      else if (button.dataset.deleteResource && confirm('Delete this rescue resource? Allocated resources cannot be deleted.')) { await api(`/api/resources/${button.dataset.deleteResource}`, { method: 'DELETE' }); notify('Resource deleted.'); await loadAll(); }
      else if (button.dataset.responseStatus) { await api(`/api/responses/${button.dataset.responseStatus}/status`, { method: 'PATCH', body: JSON.stringify({ status: button.dataset.nextStatus }) }); notify(`Response moved to ${button.dataset.nextStatus.replaceAll('_', ' ')}.`); await loadAll(); }
    } catch (error) { notify(error.message, true); }
  });

  const initialClaims = state.token ? decodeJwt(state.token) : null;
  if (initialClaims && (!initialClaims.exp || initialClaims.exp > Date.now() / 1000)) applySession(state.token, { username: initialClaims.sub, role: initialClaims.role });
  else if (state.token) signOut(false);
  setInterval(() => {
    if (!state.token) return;
    if (state.user?.exp && state.user.exp <= Math.floor(Date.now() / 1000)) {
      signOut(true, 'Your session expired. Please sign in again.');
      return;
    }
    updateTokenPreview($('#token-preview').textContent === state.token);
    void loadAll();
  }, 30000);
})();
