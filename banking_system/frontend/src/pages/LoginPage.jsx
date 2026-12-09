import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { errorMessage } from "../api/client";
import WakeUpBanner from "../components/WakeUpBanner";
import Icon from "../components/Icons";

export default function LoginPage() {
  const { session, login, demoLogin, register } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [email, setEmail] = useState("");
  const [fullName, setFullName] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  if (session) return <Navigate to="/" replace />;

  async function run(action) {
    setError("");
    setBusy(true);
    try { await action(); navigate("/"); }
    catch (e) { setError(errorMessage(e)); }
    finally { setBusy(false); }
  }

  function submit(event) {
    event.preventDefault();
    run(() => (mode === "login" ? login(username, password) : register(username, email, fullName, password)));
  }

  return (
    <>
      <WakeUpBanner />
      <main className="login-layout">
        <section className="login-brand-panel">
          <Link className="brand" to="/home"><span className="brand-mark"><Icon name="bank" /></span><span>People's Bank</span></Link>
          <div className="login-copy"><h1>People's Bank</h1><p>A portfolio project built with React and Spring Boot. All data is fake and resets nightly.</p></div>
        </section>
        <div className="login-content">
          <section className="login-demo">
            <h2>Try it in one click</h2>
            <div className="role-cards">{["CUSTOMER", "CASHIER", "MANAGER"].map((role) =>
              <button className="role-card" key={role} disabled={busy} onClick={() => run(() => demoLogin(role))}>
                <strong>{role.charAt(0) + role.slice(1).toLowerCase()}</strong>
                <span>{role === "CUSTOMER" ? "Manage everyday banking" : role === "CASHIER" ? "Serve customers at the counter" : "Review operations and staff"}</span>
              </button>)}</div>
          </section>
          <div className="login-divider">Or use your account</div>
          <form className="login-form" onSubmit={submit}>
          <h2>{mode === "login" ? "Log in" : "Create a customer account"}</h2>
          <label className="field"><span>Username</span>
          <input value={username} onChange={(event) => setUsername(event.target.value)} required minLength={3} /></label>
          {mode === "register" && <>
            <label className="field"><span>Full name</span>
            <input value={fullName} onChange={(event) => setFullName(event.target.value)} required maxLength={120} /></label>
            <label className="field"><span>Email</span>
            <input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
          </>}
          <label className="field"><span>Password</span>
          <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} required minLength={8} /></label>
          {error && <div className="err" role="alert">{error}</div>}
          <div className="row form-actions">
            <button disabled={busy}>{mode === "login" ? "Log in" : "Register"}</button>
            <button type="button" className="secondary" onClick={() => setMode(mode === "login" ? "register" : "login")}>
              {mode === "login" ? "Need an account?" : "Have an account?"}
            </button>
          </div>
          </form>
        </div>
      </main>
    </>
  );
}