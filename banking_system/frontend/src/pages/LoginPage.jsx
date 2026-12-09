import { useRef, useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { errorMessage } from "../api/client";
import WakeUpBanner from "../components/WakeUpBanner";
import Icon from "../components/Icons";
import FloatField from "../components/FloatField";
import SiteFooter from "../components/SiteFooter";
import TopNav from "../components/TopNav";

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
  const demoRef = useRef(null);
  const loginCardRef = useRef(null);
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
      <TopNav />
      <WakeUpBanner />
      <main id="main" className="login-page">
        <section className="login-hero">
          <span className="login-orb login-orb-one" aria-hidden="true"></span><span className="login-orb login-orb-two" aria-hidden="true"></span>
          <div className="login-hero-inner">
            <div className="login-welcome">
              <span className="login-greeting">Hello!</span>
              <h1>Welcome to People's Bank</h1>
              <div className="login-new-here"><h2>New here?</h2><p>Create a customer account or explore the demo before you begin.</p>
                <div className="row"><button type="button" onClick={() => { setMode("register"); loginCardRef.current?.scrollIntoView({ block: "start" }); }}>Create account</button>
                  <button type="button" className="secondary" onClick={() => demoRef.current?.scrollIntoView({ block: "center" })}>Try a demo role</button></div>
              </div>
            </div>
            <section className="login-card" ref={loginCardRef} aria-labelledby="login-title">
              <span className="eyebrow">People's Bank net banking</span>
              <h2 id="login-title">Log in to net banking</h2>
              <form className="login-form" onSubmit={submit}>
                {mode === "register" && <p className="muted login-register-note">Create a customer account</p>}
                <FloatField label="Username" icon="user" value={username} onChange={(event) => setUsername(event.target.value)} required minLength={3} />
                {mode === "register" && <>
                  <FloatField label="Full name" icon="person" value={fullName} onChange={(event) => setFullName(event.target.value)} required maxLength={120} />
                  <FloatField label="Email" icon="building" type="email" value={email} onChange={(event) => setEmail(event.target.value)} required />
                </>}
                <FloatField label="Password" icon="lock" type="password" value={password} onChange={(event) => setPassword(event.target.value)} required minLength={8} helperText="Passwords are case-sensitive" />
                {error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
                <button className="login-submit" disabled={busy}>{mode === "login" ? "Log in" : "Register"}</button>
                <button type="button" className="login-mode-toggle" onClick={() => setMode(mode === "login" ? "register" : "login")}>
                  {mode === "login" ? "Need an account?" : "Have an account?"}
                </button>
              </form>
              <div className="login-divider">Or try a demo role</div>
              <div className="login-demo" ref={demoRef}>
                <div className="role-cards">{["CUSTOMER", "CASHIER", "MANAGER"].map((role) =>
                  <button className="role-card" key={role} disabled={busy} onClick={() => run(() => demoLogin(role))}>
                    <strong>{role.charAt(0) + role.slice(1).toLowerCase()}</strong>
                    <span>{role === "CUSTOMER" ? "Manage everyday banking" : role === "CASHIER" ? "Serve customers at the counter" : "Review operations and staff"}</span>
                  </button>)}</div>
              </div>
            </section>
          </div>
          <svg className="login-wave" viewBox="0 0 1440 120" preserveAspectRatio="none" aria-hidden="true"><path d="M0 50C260 120 450 8 730 55s440 65 710-5v70H0Z" /></svg>
        </section>
        <section className="safety-band" aria-labelledby="safety-title">
          <div className="safety-band-inner"><h2 id="safety-title">Stay safe online</h2><ul>
            <li><Icon name="shield" /><span>Never share your password or one-time codes</span></li>
            <li><Icon name="lock" /><span>Check the address bar before you log in</span></li>
            <li><Icon name="check" /><span>Log out when you finish</span></li>
          </ul></div>
        </section>
      </main>
      <SiteFooter />
    </>
  );
}