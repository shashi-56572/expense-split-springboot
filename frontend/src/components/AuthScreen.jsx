import { useState } from "react";
import { api, setToken } from "../api";

/**
 * Login / Register screen.
 * One form, switched by the "mode" state (login or register).
 */
export default function AuthScreen({ onLoggedIn }) {
  const [mode, setMode] = useState("login"); // "login" ya "register"
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault(); // stop the browser from reloading the page
    setError("");
    setBusy(true);

    try {
      const result =
        mode === "login"
          ? await api.login(email, password)
          : await api.register(name, email, password);

      // Save the token, then tell App that the login worked
      setToken(result.token);
      onLoggedIn(result.user);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <div className="brand">
          <span className="brand-mark">₹</span>
          <div>
            <h1>Expense Split</h1>
            <p className="muted">Shared expenses, simple maths</p>
          </div>
        </div>

        <div className="tabs">
          <button
            type="button"
            className={mode === "login" ? "tab active" : "tab"}
            onClick={() => setMode("login")}
          >
            Login
          </button>
          <button
            type="button"
            className={mode === "register" ? "tab active" : "tab"}
            onClick={() => setMode("register")}
          >
            Create account
          </button>
        </div>

        {mode === "register" && (
          <label>
            Naam
            <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Your name" />
          </label>
        )}

        <label>
          Email
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="you@example.com"
          />
        </label>

        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="at least 6 characters"
          />
        </label>

        {error && <p className="error">{error}</p>}

        <button className="primary" type="submit" disabled={busy}>
          {busy ? "Please wait..." : mode === "login" ? "Login" : "Create account"}
        </button>

        <p className="hint">
          Demo login: <b>shashi@example.com</b> / <b>password123</b>
        </p>
      </form>
    </div>
  );
}
