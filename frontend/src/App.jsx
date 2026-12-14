import { useState } from 'react'
import { BrowserRouter, Routes, Route, Navigate, Link, useParams, useNavigate } from 'react-router-dom'
import { AuthProvider, useAuth } from './context/AuthContext'
import { authApi, orgApi, projectApi, taskApi } from './api'

function NavBar() {
  const { token, user, logout } = useAuth()
  if (!token) return null
  return (
    <nav className="nav">
      <Link to="/" className="brand">PM Dashboard</Link>
      <span className="spacer" />
      {user && <span className="muted">{user.email}</span>}
      <Link to="/organizations" className="link">Organizations</Link>
      <Link to="/projects" className="link">Projects</Link>
      <button className="link" onClick={logout} style={{ color: '#dc2626', textDecoration: 'none' }}>Sign out</button>
    </nav>
  )
}

function Login() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fullName, setFullName] = useState('')
  const [orgName, setOrgName] = useState('')
  const [err, setErr] = useState('')
  const [mode, setMode] = useState('login')

  const handle = async (e) => {
    e.preventDefault()
    setErr('')
    try {
      const data = mode === 'login'
        ? await authApi.login({ email, password })
        : await authApi.register({ email, password, fullName, organizationName: orgName })
      login(data)
      window.location.href = '/organizations'
    } catch (e) { setErr(e.message || 'Failed') }
  }

  return (
    <div className="container form">
      <h1>{mode === 'login' ? 'Sign in' : 'Create account'}</h1>
      <p>{mode === 'login' ? 'Sign in to your account' : 'Register and create your first organization'}</p>
      {err && <div className="err">{err}</div>}
      <form onSubmit={handle}>
        <div className="field">
          <label>Email</label>
          <input className="input" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div className="field">
          <label>Password</label>
          <input className="input" type="password" required minLength="6" value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        <div className="field">
          <label>Full name</label>
          <input className="input" type="text" required value={fullName} onChange={(e) => setFullName(e.target.value)} />
        </div>
        {mode === 'register' && (
          <div className="field">
            <label>Your organization name</label>
            <input className="input" required value={orgName} onChange={(e) => setOrgName(e.target.value)} />
          </div>
        )}
        <button className="btn primary" type="submit">{mode === 'login' ? 'Sign in' : 'Create account'}</button>
      </form>
      <p className="muted" style={{ marginTop: 16 }}>
        {mode === 'login' ? "Don't have an account? " : 'Already have an account? '}
        <button className="link-btn" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'Create an account' : 'Sign in'}
        </button>
      </p>
    </div>
  )
}

function Organizations() {
  const { orgId, selectOrg, user } = useAuth()
  const [orgs, setOrgs] = useState([])
  const [name, setName] = useState('')
  const [err, setErr] = useState('')

  async function load() {
    try { setOrgs(await orgApi.list()) } catch (e) { setErr(e.message) }
  }

  async function createOrg(e) {
    e.preventDefault()
    setErr('')
    try {
      const created = await orgApi.create({ name })
      setOrgs([...orgs, created])
      setName('')
      selectOrg(created.id)
    } catch (e) { setErr(e.message) }
  }

  async function remove(orgId) {
    if (!window.confirm('Delete this organization? All its projects and tasks will be removed.')) return
    try {
      await orgApi.remove(orgId)
      setOrgs(orgs.filter((o) => o.id !== orgId))
    } catch (e) { setErr(e.message) }
  }

  if (!user) return null
  return (
    <div className="container">
      <h1>Organizations</h1>
      {err && <div className="err">{err}</div>}
      <div className="card">
        <h2>Your organizations</h2>
        {orgs.length === 0 && <p className="empty">No organizations yet. Create one below.</p>}
        {orgs.map((o) => (
          <div key={o.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', padding: '8px 0', borderBottom: '1px solid #f3f4f6' }}>
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              <div style={{ fontWeight: 600 }}>{o.name}</div>
              <div className="muted">{o.slug}</div>
            </div>
            <div style={{ display: 'flex', gap: '8px' }}>
              <button className="link-btn" style={{ color: orgId === o.id ? '#2563eb' : '#6b7280' }} onClick={() => selectOrg(o.id)}>
                {orgId === o.id ? 'Selected' : 'Select'}
              </button>
              <button className="link-btn danger" onClick={() => remove(o.id)}>Delete</button>
            </div>
          </div>
        ))}
      </div>
      <div className="card">
        <h2>Create organization</h2>
        <form onSubmit={createOrg} style={{ display: 'flex', gap: 10, alignItems: 'center', maxWidth: 420 }}>
          <input className="input" placeholder="Organization name" required value={name} onChange={(e) => setName(e.target.value)} />
          <button className="btn primary">Create</button>
        </form>
      </div>
      <p className="muted">Select an organization to manage its projects and tasks.</p>
    </div>
  )
}

function Projects() {
  const { orgId, selectOrg, user } = useAuth()
  const [projects, setProjects] = useState([])
  const [name, setName] = useState('')
  const [code, setCode] = useState('')
  const [err, setErr] = useState('')
  const [loading, setLoading] = useState(false)

  async function load() {
    if (!orgId) return
    setLoading(true)
    try { setProjects(await projectApi.list(orgId)) } catch (e) { setErr(e.message) }
    finally { setLoading(false) }
  }

  async function createProject(e) {
    e.preventDefault()
    setErr('')
    if (!orgId) return
    try {
      const created = await projectApi.create(orgId, { name, code, description: '' })
      setProjects([...projects, created])
      setName('')
      setCode('')
    } catch (e) { setErr(e.message) }
  }

  async function remove(projectId) {
    if (!window.confirm('Delete this project? Its tasks will be removed too.')) return
    try {
      await projectApi.remove(projectId)
      setProjects(projects.filter((p) => p.id !== projectId))
    } catch (e) { setErr(e.message) }
  }

  if (!user) return null
  if (!orgId) {
    return (
      <div className="container">
        <h1>Projects</h1>
        <div className="card">
          Select an organization from the Organizations page to view and manage its projects.
        </div>
      </div>
    )
  }
  return (
    <div className="container">
      <h1>Projects</h1>
      {err && <div className="err">{err}</div>}
      <div className="card">
        <h2>Projects in this organization</h2>
        {loading ? <p>Loading…</p> : null}
        {projects.length === 0 && !loading && <p className="empty">No projects yet.</p>}
        <table className="table">
          <thead>
            <tr><th>Name</th><th>Code</th><th>Status</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {projects.map((p) => (
              <tr key={p.id}>
                <td>{p.name}</td>
                <td>{p.code}</td>
                <td><span className={`badge ${p.status.toLowerCase()}`}>{p.status}</span></td>
                <td>
                  <Link to={`/projects/${p.id}`} className="link-btn">Open</Link>{' '}
                  <button className="link-btn danger" onClick={() => remove(p.id)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card" style={{ maxWidth: 420 }}>
        <h2>Create project</h2>
        <form onSubmit={createProject} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div className="field">
            <label>Name</label>
            <input className="input" required value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div className="field">
            <label>Code (e.g. WEB)</label>
            <input className="input" value={code} onChange={(e) => setCode(e.target.value)} />
          </div>
          <button className="btn primary">Create project</button>
        </form>
      </div>
    </div>
  )
}

function ProjectTasks() {
  const { projectId } = useParams()
  const { orgId } = useAuth()
  const [tasks, setTasks] = useState([])
  const [project, setProject] = useState(null)
  const [title, setTitle] = useState('')
  const [desc, setDesc] = useState('')
  const [status, setStatus] = useState('TODO')
  const [priority, setPriority] = useState('MEDIUM')
  const [err, setErr] = useState('')

  async function load() {
    if (!projectId || !orgId) return
    try {
      const [p, t] = await Promise.all([projectApi.get(projectId), taskApi.list(projectId, orgId)])
      setProject(p)
      setTasks(t)
    } catch (e) { setErr(e.message) }
  }

  async function createTask(e) {
    e.preventDefault()
    setErr('')
    try {
      const created = await taskApi.create(projectId, orgId, { title, description: desc, status, priority })
      setTasks([...tasks, created])
      setTitle('')
      setDesc('')
    } catch (e) { setErr(e.message) }
  }

  async function updateTask(t) {
    try {
      const updated = await taskApi.update(t.id, { title: t.title, description: t.description, status: t.status, priority: t.priority })
      setTasks(tasks.map((x) => (x.id === t.id ? updated : x)))
    } catch (e) { setErr(e.message) }
  }

  async function removeTask(id) {
    if (!window.confirm('Delete this task?')) return
    try {
      await taskApi.remove(id)
      setTasks(tasks.filter((t) => t.id !== id))
    } catch (e) { setErr(e.message) }
  }

  const statuses = ['TODO', 'IN_PROGRESS', 'DONE', 'CLOSED']
  const priorities = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']

  if (!project) return <div className="container card">Loading…</div>
  return (
    <div className="container">
      <nav style={{ marginBottom: 16 }}><Link to="/projects" className="link-btn">← Projects</Link></nav>
      <h1>{project.name}</h1>
      <p className="muted">{project.description || 'No description'}</p>
      {err && <div className="err">{err}</div>}
      <div className="card">
        <h2>Tasks</h2>
        <form onSubmit={createTask} style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 16, flexWrap: 'wrap' }}>
          <div className="field" style={{ marginBottom: 0, minWidth: 200 }}>
            <label>Title</label>
            <input className="input" required value={title} onChange={(e) => setTitle(e.target.value)} />
          </div>
          <div className="field" style={{ marginBottom: 0, minWidth: 260 }}>
            <label>Description</label>
            <input className="input" value={desc} onChange={(e) => setDesc(e.target.value)} />
          </div>
          <div className="field" style={{ marginBottom: 0 }}>
            <label>Status</label>
            <select className="input" value={status} onChange={(e) => setStatus(e.target.value)}>
              {statuses.map((s) => <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
            </select>
          </div>
          <div className="field" style={{ marginBottom: 0 }}>
            <label>Priority</label>
            <select className="input" value={priority} onChange={(e) => setPriority(e.target.value)}>
              {priorities.map((p) => <option key={p} value={p}>{p}</option>)}
            </select>
          </div>
          <button className="btn primary">Add task</button>
        </form>
        <table className="table">
          <thead>
            <tr><th>Title</th><th>Status</th><th>Priority</th><th>Due date</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {tasks.map((t) => (
              <tr key={t.id}>
                <td>{t.title}</td>
                <td><span className={`badge ${t.status.toLowerCase()}`}>{t.status}</span></td>
                <td><span className={`badge ${t.priority.toLowerCase()}`}>{t.priority}</span></td>
                <td>{t.dueDate || '—'}</td>
                <td style={{ display: 'flex', gap: 6 }}>
                  <input className="input" style={{ width: 150, fontSize: '0.85rem' }} value={t.title} onChange={(e) => updateTask({ ...t, title: e.target.value })} />
                  <select className="input" style={{ fontSize: '0.85rem' }} value={t.status} onChange={(e) => updateTask({ ...t, status: e.target.value })}>
                    {statuses.map((s) => <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
                  </select>
                  <button className="link-btn danger" onClick={() => removeTask(t.id)} style={{ padding: 0 }}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function App() {
  const { token, loading } = useAuth()
  if (loading) return <div className="container">Loading…</div>
  return (
    <BrowserRouter>
      <NavBar />
      <Routes>
        <Route path="/" element={token ? <Navigate to="/organizations" replace /> : <Login />} />
        <Route path="/login" element={<Login />} />
        <Route path="/organizations" element={<Organizations />} />
        <Route path="/projects" element={<Projects />} />
        <Route path="/projects/:projectId" element={<ProjectTasks />} />
      </Routes>
    </BrowserRouter>
  )
}

export default function Main() {
  return <AuthProvider><App /></AuthProvider>
}
