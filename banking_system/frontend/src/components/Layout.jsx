import { Link, NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { initials, sentenceCase } from "../presentation";
import Icon from "./Icons";
import WakeUpBanner from "./WakeUpBanner";

export default function Layout() {
  const { session, logout } = useAuth();
  const links = [
    ["Dashboard", "/"],
    ["Accounts", "/accounts"],
    ...(session.role === "CUSTOMER" ? [["Loans", "/loans"], ["Transfer", "/transfer"]] : []),
    ...(session.role === "CASHIER" || session.role === "MANAGER" ? [["Counter", "/counter"]] : []),
    ...(session.role === "MANAGER" ? [["Approvals", "/approvals"], ["Staff", "/staff"], ["Audit", "/audit"]] : []),
  ];
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <Link className="brand" to={session ? "/" : "/home"}><span className="brand-mark"><Icon name="bank" /></span><span>People's Bank</span></Link>
        <nav className="sidebar-nav" aria-label="Main navigation">
          {links.map(([label, path]) => <NavLink key={path} to={path} end={path === "/"}>
            <Icon name={{ Dashboard: "dashboard", Accounts: "wallet", Loans: "loan", Transfer: "transfer", Counter: "counter", Approvals: "approvals", Staff: "staff", Audit: "audit" }[label]} />
            <span>{label}</span>
          </NavLink>)}
        </nav>
        <div className="user-card">
          <span className="avatar">{initials(session.fullName)}</span>
          <div className="user-details"><strong>{session.fullName}</strong><span>{sentenceCase(session.role)}</span></div>
          <button className="ghost sign-out" onClick={logout}>Sign out</button>
        </div>
      </aside>
      <div className="app-main">
        <WakeUpBanner />
        <main className="page"><Outlet /></main>
      </div>
    </div>
  );
}