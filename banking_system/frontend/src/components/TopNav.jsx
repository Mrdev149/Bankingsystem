import { useEffect, useRef, useState } from "react";
import { Link, NavLink, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { initials, sentenceCase } from "../presentation";
import Icon from "./Icons";
import LoginPrompt from "./LoginPrompt";
import { navMenus } from "./navMenus";

export default function TopNav() {
  const { session, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const nav = useRef(null);
  const hamburger = useRef(null);
  const triggerRefs = useRef({});
  const menuItemRefs = useRef({});
  const pendingRowFocus = useRef(null);
  const [openGroup, setOpenGroup] = useState(null);
  const [activeIndex, setActiveIndex] = useState(0);
  const [panelLeft, setPanelLeft] = useState(16);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [prompt, setPrompt] = useState(null);

  useEffect(() => {
    function handlePointerDown(event) {
      const target = event.target instanceof Element ? event.target : null;
      if (openGroup && !target?.closest(`[data-nav-menu="${openGroup}"]`)) setOpenGroup(null);
      if (!target || !nav.current?.contains(target)) setMobileOpen(false);
    }
    function handleEscape(event) {
      if (event.key === "Escape" && !prompt) {
        if (openGroup) {
          event.preventDefault();
          triggerRefs.current[openGroup]?.focus();
          setOpenGroup(null);
          pendingRowFocus.current = null;
        } else if (mobileOpen) {
          event.preventDefault();
          setMobileOpen(false);
          hamburger.current?.focus();
        }
      }
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [mobileOpen, openGroup, prompt]);

  useEffect(() => {
    setOpenGroup(null);
    setMobileOpen(false);
    pendingRowFocus.current = null;
  }, [location.pathname]);

  useEffect(() => {
    if (!openGroup || openGroup === "operations") return undefined;
    function updatePanelPosition() {
      const trigger = triggerRefs.current[openGroup];
      if (!trigger) return;
      const desiredWidth = openGroup === "contact" ? 360 : 820;
      const panelWidth = Math.min(desiredWidth, window.innerWidth - 32);
      setPanelLeft(Math.max(16, Math.min(trigger.getBoundingClientRect().left, window.innerWidth - panelWidth - 16)));
    }
    updatePanelPosition();
    window.addEventListener("resize", updatePanelPosition);
    return () => window.removeEventListener("resize", updatePanelPosition);
  }, [openGroup]);

  useEffect(() => {
    if (!openGroup || pendingRowFocus.current !== openGroup) return;
    pendingRowFocus.current = null;
    if (openGroup !== "operations") menuItemRefs.current[openGroup]?.[activeIndex]?.focus();
  }, [activeIndex, openGroup]);

  function openService(path) {
    setOpenGroup(null);
    setMobileOpen(false);
    pendingRowFocus.current = null;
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

  function setDesktopPanelPosition(name, trigger) {
    if (name === "operations") return;
    const desiredWidth = name === "contact" ? 360 : 820;
    const panelWidth = Math.min(desiredWidth, window.innerWidth - 32);
    setPanelLeft(Math.max(16, Math.min(trigger.getBoundingClientRect().left, window.innerWidth - panelWidth - 16)));
  }

  function toggleGroup(name, event) {
    if (openGroup === name) {
      setOpenGroup(null);
      pendingRowFocus.current = null;
      return;
    }
    if (name !== "operations") setDesktopPanelPosition(name, event.currentTarget);
    setActiveIndex(0);
    setOpenGroup(name);
  }

  function toggleFromKeyboard(name, event) {
    if (event.key === "Enter" || event.key === " ") pendingRowFocus.current = name;
  }

  function moveMenuFocus(name, index, key, event) {
    const count = navMenus[name].items.length;
    let nextIndex = index;
    if (key === "ArrowDown") nextIndex = (index + 1) % count;
    if (key === "ArrowUp") nextIndex = (index - 1 + count) % count;
    if (key === "Home") nextIndex = 0;
    if (key === "End") nextIndex = count - 1;
    if (!["ArrowDown", "ArrowUp", "Home", "End"].includes(key)) return;
    event.preventDefault();
    setActiveIndex(nextIndex);
    menuItemRefs.current[name]?.[nextIndex]?.focus();
  }

  function activateMenuItem(group, item) {
    if (group === "loans") openService("/loans");
    if (group === "accounts") openService(item.id === "fixed-deposit" ? "fixed" : "/");
  }

  function renderMegaGroup(name) {
    const menu = navMenus[name];
    const isOpen = openGroup === name;
    const activeItem = menu.items[activeIndex] || menu.items[0];
    return (
      <div className={`top-nav-group mega-nav-group${isOpen ? " is-open" : ""}`} data-nav-menu={name}>
        <button ref={(element) => { triggerRefs.current[name] = element; }} id={`${name}-trigger`}
          className="top-nav-link" type="button" aria-expanded={isOpen} aria-haspopup="true"
          aria-controls={`${name}-menu`} onKeyDown={(event) => toggleFromKeyboard(name, event)}
          onClick={(event) => toggleGroup(name, event)}>
          {menu.label}<Icon className="nav-chevron-icon" name="chevronDown" />
        </button>
        <div id={`${name}-menu`} className={`mega-menu-panel${name === "contact" ? " contact-mega-menu" : ""}`}
          style={{ left: `${panelLeft}px` }} role="region" aria-labelledby={`${name}-trigger`} hidden={!isOpen}>
          {name === "contact" ? <div className="contact-menu-inner">
            <h2 className="contact-menu-title">{menu.label}</h2>
            <ul className="contact-menu-list">
              {menu.items.map((item) => <li className="contact-menu-item" key={item.id}>
                <Icon name={item.icon} />
                <span><strong>{item.name} <span>{item.number}</span></strong><small>{item.note}</small></span>
              </li>)}
            </ul>
          </div> : <>
            <div className="mega-menu-inner">
              <div className="mega-menu-list">
                {menu.items.map((item, index) => <button key={item.id} ref={(element) => {
                  if (!menuItemRefs.current[name]) menuItemRefs.current[name] = [];
                  menuItemRefs.current[name][index] = element;
                }} type="button" tabIndex={isOpen && activeIndex === index ? 0 : -1}
                  className={`mega-menu-item${activeIndex === index ? " is-active" : ""}`}
                  onMouseEnter={() => setActiveIndex(index)} onFocus={() => setActiveIndex(index)}
                  onKeyDown={(event) => moveMenuFocus(name, index, event.key, event)}
                  onClick={() => activateMenuItem(name, item)}>
                  <Icon className="mega-menu-item-icon" name={item.icon} />
                  <span className="mega-menu-item-copy"><span className="mega-menu-item-heading"><span>{item.name}</span>{item.rate && <small>{item.rate}</small>}</span>
                    <span className="mega-menu-mobile-description">{item.bullets[0]}</span></span>
                  <Icon className="mega-menu-item-chevron" name="chevronRight" />
                </button>)}
              </div>
              <aside className="mega-menu-preview" aria-live="polite">
                <div className="mega-menu-explore">Explore more <Icon name="chevronRight" /></div>
                <h2>{activeItem.name}{activeItem.rate ? <small>{activeItem.rate}</small> : null}</h2>
                <ul>{activeItem.bullets.map((bullet) => <li key={bullet}>{bullet}</li>)}</ul>
              </aside>
            </div>
            {!session && <p className="mega-menu-footer">Please log in to explore more.</p>}
          </>}
          {name === "contact" && !session && <p className="mega-menu-footer">Please log in to explore more.</p>}
        </div>
      </div>
    );
  }

  function renderOperationsGroup() {
    const isOpen = openGroup === "operations";
    return (
      <div className={`top-nav-group compact-nav-group${isOpen ? " is-open" : ""}`} data-nav-menu="operations">
        <button ref={(element) => { triggerRefs.current.operations = element; }} id="operations-trigger"
          className="top-nav-link" type="button" aria-expanded={isOpen} aria-haspopup="true"
          aria-controls="operations-menu" onKeyDown={(event) => toggleFromKeyboard("operations", event)}
          onClick={(event) => toggleGroup("operations", event)}>
          Operations<Icon className="nav-chevron-icon" name="chevronDown" />
        </button>
        <div id="operations-menu" className="compact-dropdown" role="region" aria-labelledby="operations-trigger" hidden={!isOpen}>
          {[["Loan approvals", "/approvals", "approvals"], ["Staff", "/staff", "staff"], ["Audit", "/audit", "audit"]].map(([label, path, icon]) => <NavLink key={path} className="top-dropdown-item" to={path} onClick={() => setOpenGroup(null)}>
            <Icon name={icon} /><span>{label}</span>
          </NavLink>)}
        </div>
      </div>
    );
  }

  const roleLinks = [
    ["Dashboard", "/", "dashboard"],
    ["Accounts", "/accounts", "wallet"],
    ...(session?.role === "CUSTOMER" ? [["Loans", "/loans", "loan"], ["Transfer", "/transfer", "transfer"]] : []),
    ...(session?.role === "CASHIER" || session?.role === "MANAGER" ? [["Counter", "/counter", "counter"]] : []),
  ];

  return (
    <>
      <div className="utility-strip">
        <div className="utility-strip-inner"><a href="#main">Skip to main content</a><span>Customer care 1800-000-0101</span></div>
      </div>
      <header className="public-nav" ref={nav}>
        <div className="public-nav-inner">
          <Link className="public-brand" to={session ? "/" : "/home"} onClick={() => { setOpenGroup(null); setMobileOpen(false); }}>
            <span className="brand-mark"><Icon name="bank" /></span><span>People's Bank</span>
          </Link>
          <button className="mobile-menu-toggle" type="button" aria-label={mobileOpen ? "Close navigation menu" : "Open navigation menu"}
            ref={hamburger} aria-expanded={mobileOpen} aria-controls="public-nav-panel" onClick={() => {
              setMobileOpen(!mobileOpen);
              if (mobileOpen) setOpenGroup(null);
            }}>
            <span></span><span></span><span></span>
          </button>
          <div id="public-nav-panel" className={`public-nav-panel${mobileOpen ? " is-open" : ""}`}>
            {session ? <>
              <nav className="public-nav-links authenticated-nav-links" aria-label="Main navigation">
                {roleLinks.map(([label, path, icon]) => <NavLink key={path} className={({ isActive }) => `top-nav-link${isActive ? " active" : ""}`} to={path} end={path === "/"} onClick={() => setMobileOpen(false)}>
                  <Icon name={icon} /><span>{label}</span>
                </NavLink>)}
                {session.role === "MANAGER" && renderOperationsGroup()}
                <NavLink className={({ isActive }) => `top-nav-link${isActive ? " active" : ""}`} to="/about" onClick={() => setMobileOpen(false)}>About</NavLink>
              </nav>
              <div className="public-nav-actions authenticated-actions">
                <span className="nav-user-chip"><span className="avatar">{initials(session.fullName)}</span><span className="nav-user-details"><strong>{session.fullName}</strong><small>{sentenceCase(session.role)}</small></span></span>
                <button className="nav-auth-button" type="button" onClick={signOut}>Sign out</button>
              </div>
            </> : <>
              <nav className="public-nav-links" aria-label="Main navigation">
                {renderMegaGroup("loans")}
                <button className="top-nav-link" type="button" onClick={() => openService("/transfer")}>Transfer</button>
                {renderMegaGroup("accounts")}
                {renderMegaGroup("contact")}
                <NavLink className={({ isActive }) => `top-nav-link${isActive ? " active" : ""}`} to="/about" onClick={() => setMobileOpen(false)}>About</NavLink>
              </nav>
              <div className="public-nav-actions">
                <Link className="nav-auth-button" to="/login" onClick={() => setMobileOpen(false)}>Login</Link>
              </div>
            </>}
          </div>
        </div>
      </header>
      {openGroup && !mobileOpen && <button className="mega-menu-scrim" type="button" aria-label="Close navigation menu"
        onClick={() => setOpenGroup(null)} />}
      <LoginPrompt open={Boolean(prompt)} unavailable={prompt === "unavailable"} onClose={() => setPrompt(null)} onLogin={() => {
        setPrompt(null);
        navigate("/login");
      }} />
    </>
  );
}