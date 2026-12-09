import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import Icon from "./Icons";
import LoginPrompt from "./LoginPrompt";

const loanItems = [
  ["Home loan", "8.50% p.a."],
  ["Car loan", "9.50% p.a."],
  ["Personal loan", "12.00% p.a."],
  ["Education loan", "9.00% p.a."],
];

const contactItems = [
  ["Customer care", "1800-000-0101"],
  ["Loans helpdesk", "1800-000-0102"],
  ["Account support", "1800-000-0103"],
];

export default function TopNav() {
  const { session, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const nav = useRef(null);
  const closeTimer = useRef(null);
  const openedByFocus = useRef(false);
  const [openGroup, setOpenGroup] = useState(null);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [prompt, setPrompt] = useState(null);

  useEffect(() => {
    function handlePointerDown(event) {
      if (!nav.current?.contains(event.target)) {
        setOpenGroup(null);
        setMobileOpen(false);
      }
    }
    function handleEscape(event) {
      if (event.key === "Escape" && !prompt) {
        setOpenGroup(null);
        setMobileOpen(false);
      }
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleEscape);
      window.clearTimeout(closeTimer.current);
    };
  }, [prompt]);

  useEffect(() => {
    setOpenGroup(null);
    setMobileOpen(false);
  }, [location.pathname]);

  function openService(path) {
    setOpenGroup(null);
    setMobileOpen(false);
    if (path === "fixed") {
      setPrompt(session ? "unavailable" : "login");
    } else if (!session) {
      setPrompt("login");
    } else {
      navigate(path);
    }
  }

  function signOut() {
    logout();
    navigate("/home");
  }

  function enterGroup(name) {
    window.clearTimeout(closeTimer.current);
    setOpenGroup(name);
  }

  function leaveGroup(name) {
    window.clearTimeout(closeTimer.current);
    closeTimer.current = window.setTimeout(() => {
      setOpenGroup((current) => current === name ? null : current);
    }, 140);
  }

  function renderGroup(name, label, content) {
    const isOpen = openGroup === name;
    return (
      <div className={`top-nav-group${isOpen ? " is-open" : ""}`} onMouseEnter={() => enterGroup(name)} onMouseLeave={() => leaveGroup(name)}
        onBlurCapture={(event) => {
          if (!event.currentTarget.contains(event.relatedTarget)) setOpenGroup((current) => current === name ? null : current);
        }}>
        <button className="top-nav-link" type="button" aria-expanded={isOpen} aria-haspopup="true"
          onFocus={() => { openedByFocus.current = true; enterGroup(name); }}
          onClick={() => {
            if (openedByFocus.current) {
              openedByFocus.current = false;
              setOpenGroup(name);
            } else {
              setOpenGroup((current) => current === name ? null : name);
            }
          }}>
          {label}<span className="nav-chevron" aria-hidden="true">⌄</span>
        </button>
        {isOpen && <div className={`top-dropdown${name === "contact" ? " contact-dropdown" : ""}`}>
          {content}
        </div>}
      </div>
    );
  }

  const accountItems = ["Savings account", "Fixed deposit", "Current account"];

  return (
    <>
      <header className="public-nav" ref={nav}>
        <div className="public-nav-inner">
          <Link className="public-brand" to="/home" onClick={() => { setOpenGroup(null); setMobileOpen(false); }}>
            <span className="brand-mark"><Icon name="bank" /></span><span>People's Bank</span>
          </Link>
          <button className="mobile-menu-toggle" type="button" aria-label={mobileOpen ? "Close navigation menu" : "Open navigation menu"}
            aria-expanded={mobileOpen} aria-controls="public-nav-panel" onClick={() => setMobileOpen(!mobileOpen)}>
            <span></span><span></span><span></span>
          </button>
          <div id="public-nav-panel" className={`public-nav-panel${mobileOpen ? " is-open" : ""}`}>
            <nav className="public-nav-links" aria-label="Main navigation">
              {renderGroup("loans", "Loans", loanItems.map(([name, rate]) => <button key={name} type="button" className="top-dropdown-item"
                onClick={() => openService("/loans")}><span>{name}</span><small>{rate}</small></button>))}
              <button className="top-nav-link" type="button" onClick={() => openService("/transfer")}>Transfer</button>
              {renderGroup("accounts", "Accounts", accountItems.map((name) => <button key={name} type="button" className="top-dropdown-item"
                onClick={() => openService(name === "Fixed deposit" ? "fixed" : "/")}><span>{name}</span></button>))}
              {renderGroup("contact", "Contact us", contactItems.map(([label, number]) => <div className="contact-item" key={label}>
                <span>{label}</span><strong>{number}</strong></div>))}
            </nav>
            <div className="public-nav-actions">
              {session ? <button className="nav-auth-button" type="button" onClick={signOut}>Sign out</button> : <Link className="nav-auth-button" to="/login" onClick={() => setMobileOpen(false)}>Login</Link>}
            </div>
          </div>
        </div>
      </header>
      <LoginPrompt open={Boolean(prompt)} unavailable={prompt === "unavailable"} onClose={() => setPrompt(null)} onLogin={() => {
        setPrompt(null);
        navigate("/login");
      }} />
    </>
  );
}