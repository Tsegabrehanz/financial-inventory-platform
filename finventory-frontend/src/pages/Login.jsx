import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { login } from "../api";

export default function Login() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(username, password);
      navigate("/dashboard", { replace: true });
    } catch (err) {
      setError(err.message || "Login failed.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="login-shell">
      <div className="login-card">
        <div className="badge-circle">
          <svg viewBox="0 0 24 24" width="26" height="26" fill="none">
            <path d="M3 3v18h18" stroke="#cadcfc" strokeWidth="2" strokeLinecap="round" />
            <path d="M7 15l4-4 3 3 5-6" stroke="#cadcfc" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
        </div>
        <h1>Financial &amp; Inventory Management</h1>
        <p className="subtitle">Sign in to view the dashboard</p>

        {error && <div className="error-banner">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="username">Username</label>
            <input
              id="username"
              type="text"
              autoComplete="username"
              autoFocus
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>
          <button type="submit" className="primary" style={{ width: "100%" }} disabled={submitting}>
            {submitting ? "Signing in..." : "Log in"}
          </button>
        </form>
        <p className="hint">Default accounts: admin / ChangeMe!123 &middot; staff / ChangeMe!456</p>
      </div>
    </div>
  );
}
