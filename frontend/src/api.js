const API_BASE = '/api'

function authHeaders(orgId) {
  const token = localStorage.getItem('pm_token')
  const headers = {}
  if (token) headers['Authorization'] = `Bearer ${token}`
  if (orgId) headers['X-Organization-Id'] = orgId
  return headers
}

async function request(path, { method = 'GET', body, orgId, headers = {} } = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers: { ...authHeaders(orgId), 'Content-Type': body ? 'application/json' : undefined, ...headers },
    body: body ? JSON.stringify(body) : undefined,
  })
  const data = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) {
    const err = new Error(data && data.message ? data.message : `Request failed (${res.status})`)
    err.status = res.status
    err.data = data
    throw err
  }
  return data
}

export const authApi = {
  register: (user) => request('/auth/register', { method: 'POST', body: user }),
  login: (user) => request('/auth/login', { method: 'POST', body: user }),
  me: () => request('/auth/me'),
}

export const orgApi = {
  list: () => request('/organizations'),
  create: (org) => request('/organizations', { method: 'POST', body: org }),
  get: (orgId) => request(`/organizations/${orgId}`),
  update: (orgId, org) => request(`/organizations/${orgId}`, { method: 'PUT', body: org }),
  remove: (orgId) => request(`/organizations/${orgId}`, { method: 'DELETE' }),
  listMembers: (orgId) => request(`/organizations/${orgId}/members`, { orgId }),
  addMember: (orgId, member) => request(`/organizations/${orgId}/members`, { method: 'POST', body: member, orgId }),
  removeMember: (orgId, userId) => request(`/organizations/${orgId}/members/${userId}`, { method: 'DELETE', orgId }),
}

export const projectApi = {
  list: (orgId) => request('/projects', { orgId }),
  create: (orgId, project) => request('/projects', { method: 'POST', body: project, orgId }),
  get: (projectId) => request(`/projects/${projectId}`),
  update: (projectId, project) => request(`/projects/${projectId}`, { method: 'PUT', body: project }),
  remove: (projectId) => request(`/projects/${projectId}`, { method: 'DELETE' }),
}

export const taskApi = {
  list: (projectId, orgId) => request(`/tasks?projectId=${encodeURIComponent(projectId)}`, { orgId }),
  create: (projectId, orgId, task) => request(`/tasks?projectId=${encodeURIComponent(projectId)}`, { method: 'POST', body: task, orgId }),
  get: (taskId) => request(`/tasks/${taskId}`),
  update: (taskId, task) => request(`/tasks/${taskId}`, { method: 'PUT', body: task }),
  remove: (taskId) => request(`/tasks/${taskId}`, { method: 'DELETE' }),
}
