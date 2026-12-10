import { useCallback, useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { money, when } from "../format";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";
import AccountCard from "../components/AccountCard";

export default function DashboardPage() {
  const { session } = useAuth();
  const [accounts, setAccounts] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [popupNotification, setPopupNotification] = useState(null);
  const [employee, setEmployee] = useState(null);
  const [error, setError] = useState("");
  const popupCloseButton = useRef(null);
  const popupStorageKey = `bank.notification.lastPopupId.${session.username}`;
  const load = useCallback(async () => {
    try {
      const [accountResult, notificationResult] = await Promise.all([
        api.get("/api/accounts"), api.get("/api/notifications"),
      ]);
      setAccounts(accountResult.data);
      setNotifications(notificationResult.data);
      if (session.role !== "CUSTOMER") {
        const staffResult = await api.get("/api/staff/me");
        setEmployee(staffResult.data);
      }
    } catch (e) { setError(errorMessage(e)); }
  }, [session.role, session.username]);
  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    const latestUnread = notifications.find((item) => !item.read);
    if (!latestUnread) return;
    try {
      const lastPopupId = Number(localStorage.getItem(popupStorageKey) || 0);
      if (lastPopupId >= Number(latestUnread.id)) return;
    } catch { /* Continue without persisted popup history. */ }
    setPopupNotification(latestUnread);
  }, [notifications, popupStorageKey]);

  useEffect(() => {
    if (!popupNotification) return undefined;
    popupCloseButton.current?.focus();
    function handleKeyDown(event) {
      if (event.key === "Escape") dismissPopup();
    }
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [popupNotification]);

  function dismissPopup() {
    if (popupNotification) {
      try { localStorage.setItem(popupStorageKey, String(popupNotification.id)); } catch { /* Ignore unavailable storage. */ }
    }
    setPopupNotification(null);
  }

  async function markRead() {
    try { await api.post("/api/notifications/read-all"); await load(); }
    catch (e) { setError(errorMessage(e)); }
  }

  return (
    <>
      {popupNotification && <div className="dialog-backdrop" onMouseDown={(event) => event.target === event.currentTarget && dismissPopup()}>
        <section className="dialog-card notification-popup" role="dialog" aria-modal="true" aria-labelledby="notification-popup-title">
          <button ref={popupCloseButton} className="dialog-close" type="button" aria-label="Close notification" onClick={dismissPopup}>×</button>
          <span className="eyebrow">New update</span>
          <h2 id="notification-popup-title">Recent notification</h2>
          <p className="notification-popup-message">{popupNotification.message}</p>
          <small className="notification-popup-time">{when(popupNotification.createdAt)}</small>
          <div className="dialog-actions row"><button type="button" onClick={dismissPopup}>Got it</button></div>
        </section>
      </div>}
      <PageHeader title="Dashboard" description="A clear view of your accounts, activity, and banking updates." />
      <section className="welcome-banner"><span className="welcome-mark"><Icon name="bank" /></span><div><span className="eyebrow">People's Bank</span><h2>Welcome back, {session.fullName}</h2><p>Your banking, at a glance.</p></div></section>
      {session.role === "CUSTOMER" && <section className="dashboard-quick-actions" aria-label="Quick actions">
        <Link className="dashboard-action-card" to="/transfer"><span className="home-icon"><Icon name="transfer" /></span><span><strong>Transfer money</strong><small>Send money between accounts</small></span><span className="home-card-arrow" aria-hidden="true">→</span></Link>
        <Link className="dashboard-action-card" to="/loans"><span className="home-icon"><Icon name="loan" /></span><span><strong>Explore loans</strong><small>Review your borrowing options</small></span><span className="home-card-arrow" aria-hidden="true">→</span></Link>
      </section>}
      {error && <div className="err" role="alert">{error}</div>}
      {employee && <section className="card"><h2>Staff profile</h2><p>{employee.jobTitle} · {employee.branch}</p>
        <p className="balance">Salary: {money(employee.salary)}</p></section>}
      <section className="card">
        <div className="section-heading"><h2>Your accounts</h2><Link to="/accounts">Manage accounts</Link></div>
        {accounts.length === 0 && <div className="empty-state"><span className="empty-state-icon"><Icon name="wallet" /></span><p>No accounts yet. Open an account to get started.</p></div>}
        <div className="account-grid">{accounts.map((account) => <AccountCard account={account} key={account.id} />)}
          {session.role === "CUSTOMER" && <Link className="open-account-tile" to="/accounts"><span className="home-icon"><Icon name="wallet" /></span><strong>Open new account</strong><span>Choose an account for your needs</span><span className="home-card-arrow" aria-hidden="true">+</span></Link>}
        </div>
      </section>
      <section className="card">
        <div className="section-heading"><h2>Notifications</h2>
          {notifications.some((item) => !item.read) && <button className="secondary" onClick={markRead}>Mark all read</button>}
        </div>
        {notifications.length === 0 ? <div className="empty-state"><span className="empty-state-icon"><Icon name="check" /></span><p>No notifications yet.</p></div> :
          <ul className="notification-list">{notifications.map((item) => <li key={item.id} className={item.read ? "read muted" : "unread"}>
            {!item.read && <span className="unread-dot" aria-label="Unread" />}
            <span>{item.message}<small>{when(item.createdAt)}</small></span></li>)}</ul>}
      </section>
    </>
  );
}