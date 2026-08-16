import { useEffect, useState } from "react";
import { createUser, listUsers, setUserStatus, ApiError } from "../api";

const ROLES = ["STAFF", "ADMIN", "SUPER_ADMIN"];

export default function Users() {
  const [users, setUsers] = useState(null);
  const [error, setError] = useState(null);
  const [showForm, setShowForm] = useState(false);

  function reload() {
    listUsers()
      .then(setUsers)
      .catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load users."));
  }

  useEffect(reload, []);

  async function toggleStatus(user) {
    try {
      await setUserStatus(user.id, !user.enabled);
      reload();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to update user status.");
    }
  }

  return (
    <>
      <h1 className="page-title">User Management</h1>
      <p className="muted" style={{ marginTop: -12, marginBottom: 20 }}>
        Only Super Admins can create accounts, assign roles, or disable logins.
      </p>
      {error && <div className="error-banner">{error}</div>}

      <div style={{ marginBottom: 16 }}>
        <button className="primary" onClick={() => setShowForm((v) => !v)}>
          {showForm ? "Cancel" : "+ New User"}
        </button>
      </div>

      {showForm && <NewUserForm onCreated={() => { setShowForm(false); reload(); }} />}

      <div className="card">
        {users === null && !error && <p className="muted">Loading...</p>}
        {users && users.length === 0 && <p className="muted">No users yet.</p>}
        {users && users.length > 0 && (
          <table className="data">
            <thead>
              <tr><th>Username</th><th>Role</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.username}</td>
                  <td><span className={`badge role-${u.role}`}>{u.role}</span></td>
                  <td>{u.enabled ? "Active" : <span className="muted">Disabled</span>}</td>
                  <td>
                    <button className="primary" onClick={() => toggleStatus(u)}>
                      {u.enabled ? "Disable" : "Enable"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}

function NewUserForm({ onCreated }) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState("STAFF");
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await createUser({ username, password, role });
      onCreated();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to create user.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="card" style={{ marginBottom: 20, maxWidth: 420 }}>
      {error && <div className="error-banner">{error}</div>}
      <form onSubmit={handleSubmit}>
        <div className="field">
          <label htmlFor="username">Username</label>
          <input id="username" required value={username} onChange={(e) => setUsername(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="password">Password</label>
          <input id="password" type="password" required minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="role">Role</label>
          <select id="role" value={role} onChange={(e) => setRole(e.target.value)}>
            {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
          </select>
        </div>
        <button type="submit" className="primary" disabled={submitting}>
          {submitting ? "Creating..." : "Create user"}
        </button>
      </form>
    </div>
  );
}
