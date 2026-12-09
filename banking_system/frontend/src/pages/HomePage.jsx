import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import Icon from "../components/Icons";
import LoginPrompt from "../components/LoginPrompt";
import TopNav from "../components/TopNav";

const loans = [
  ["Home loan", "8.50% p.a.", "A considered way to plan for a place of your own."],
  ["Car loan", "9.50% p.a.", "Finance for the journeys that matter to you."],
  ["Personal loan", "12.00% p.a.", "Flexible support for your personal plans."],
  ["Education loan", "9.00% p.a.", "Invest in learning and future opportunities."],
];

const accounts = [
  ["Savings account", "A simple everyday account for your money."],
  ["Fixed deposit", "Set aside money for a planned future."],
  ["Current account", "An account for managing day-to-day payments."],
];

const contacts = [
  ["Customer care", "1800-000-0101"],
  ["Loans helpdesk", "1800-000-0102"],
  ["Account support", "1800-000-0103"],
];

export default function HomePage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [prompt, setPrompt] = useState(null);

  function openService(path) {
    if (path === "fixed") {
      setPrompt(session ? "unavailable" : "login");
    } else if (!session) {
      setPrompt("login");
    } else {
      navigate(path);
    }
  }

  return (
    <div className="public-site">
      <TopNav />
      <main className="home-page">
        <section className="home-hero">
          <div className="home-hero-copy">
            <span className="eyebrow">Banking for your next chapter</span>
            <h1>Make room for what matters.</h1>
            <p>Everyday banking, thoughtful tools, and a clearer view of your finances—all in one place.</p>
            <div className="row home-hero-actions">
              {session ? <>
                <Link className="home-primary-button" to="/">Go to dashboard</Link>
                <Link className="home-secondary-button" to="/">Open an account</Link>
              </> : <>
                <Link className="home-primary-button" to="/login">Log in</Link>
                <Link className="home-secondary-button" to="/login">Open an account</Link>
              </>}
            </div>
          </div>
          <div className="hero-illustration" aria-hidden="true">
            <div className="hero-decoration hero-decoration-one"></div>
            <div className="hero-decoration hero-decoration-two"></div>
            <div className="hero-bank-card"><span className="hero-card-mark"><Icon name="bank" /></span><span className="hero-card-lines"></span><span className="hero-card-number">•••• &nbsp; •••• &nbsp; •••• &nbsp; 2048</span></div>
            <div className="hero-balance-card"><span>Available balance</span><strong>₹ 84,250.00</strong><small>Everyday account</small></div>
          </div>
        </section>

        <section className="home-section quick-services" aria-labelledby="quick-services-title">
          <div className="home-section-heading"><div><span className="eyebrow">At a glance</span><h2 id="quick-services-title">Quick services</h2></div></div>
          <div className="home-card-grid quick-service-grid">
            <button type="button" className="home-service-card" onClick={() => openService("/transfer")}>
              <span className="home-icon"><Icon name="transfer" /></span><strong>Transfer money</strong><span>Move money securely between accounts.</span><span className="home-card-arrow" aria-hidden="true">→</span>
            </button>
            <button type="button" className="home-service-card" onClick={() => openService("/loans")}>
              <span className="home-icon"><Icon name="loan" /></span><strong>Apply for a loan</strong><span>Explore options for your next big step.</span><span className="home-card-arrow" aria-hidden="true">→</span>
            </button>
            <button type="button" className="home-service-card" onClick={() => openService("/")}>
              <span className="home-icon"><Icon name="wallet" /></span><strong>Open an account</strong><span>Find a simple place to get started.</span><span className="home-card-arrow" aria-hidden="true">→</span>
            </button>
          </div>
        </section>

        <section className="home-section" aria-labelledby="loans-title">
          <div className="home-section-heading"><div><span className="eyebrow">Borrow with clarity</span><h2 id="loans-title">Loans for your plans</h2></div><p>Explore a few ways to fund the things you are working toward.</p></div>
          <div className="home-card-grid loan-card-grid">
            {loans.map(([name, rate, description]) => <article className="home-product-card" key={name}>
              <span className="home-icon"><Icon name="loan" /></span><h3>{name}</h3><p>{description}</p>
              <div className="product-rate"><span>Interest rate</span><strong>{rate}</strong></div>
              <button type="button" className="home-text-button" onClick={() => openService("/loans")}>Apply <span aria-hidden="true">→</span></button>
            </article>)}
          </div>
        </section>

        <section className="home-section account-section" aria-labelledby="accounts-title">
          <div className="home-section-heading"><div><span className="eyebrow">A place for your money</span><h2 id="accounts-title">Accounts</h2></div><p>Choose an account for the way you manage your money.</p></div>
          <div className="home-card-grid account-card-grid">
            {accounts.map(([name, description]) => <article className="home-product-card account-product-card" key={name}>
              <span className="home-icon"><Icon name="wallet" /></span><h3>{name}</h3><p>{description}</p>
              <button type="button" className="home-text-button" onClick={() => openService(name === "Fixed deposit" ? "fixed" : "/")}>{name === "Fixed deposit" ? "Learn more" : "Get started"} <span aria-hidden="true">→</span></button>
            </article>)}
          </div>
        </section>
      </main>

      <footer className="public-footer">
        <div className="public-footer-inner">
          <div><Link className="footer-brand" to="/home"><span className="brand-mark"><Icon name="bank" /></span><strong>People's Bank</strong></Link>
            <p>Portfolio project. All data is fake. This is not a real bank.</p></div>
          <div className="footer-contacts" aria-label="Contact information">
            {contacts.map(([label, number]) => <p key={label}><span>{label}</span><strong>{number}</strong></p>)}
          </div>
        </div>
      </footer>
      <LoginPrompt open={Boolean(prompt)} unavailable={prompt === "unavailable"} onClose={() => setPrompt(null)} onLogin={() => {
        setPrompt(null);
        navigate("/login");
      }} />
    </div>
  );
}