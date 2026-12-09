import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { money, when } from "../format";
import { sentenceCase, statusClass } from "../presentation";
import Icon from "../components/Icons";

export default function DashboardPage() {
  const { session } = useAuth();
  const [accounts, setAccounts] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [employee, setEmployee] = useState(null);
  const [error, setError] = useState("");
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
  }, [session.role]);
  useEffect(() => { load(); }, [load]);

  async function markRead() {
    try { await api.post("/api/notifications/read-all"); await load(); }
    catch (e) { setError(errorMessage(e)); }
  }

  return (
    <>
      <div className="page-header"><h1>Welcome, {session.fullName}</h1></div>
      {session.role === "CUSTOMER" && <section className="dashboard-quick-actions" aria-label="Quick actions">
        <Link className="dashboard-action-card" to="/transfer"><span className="home-icon"><Icon name="transfer" /></span><span><strong>Transfer money</strong><small>Send money between accounts</small></span><span className="home-card-arrow" aria-hidden="true">→</span></Link>
        <Link className="dashboard-action-card" to="/loans"><span className="home-icon"><Icon name="loan" /></span><span><strong>Explore loans</strong><small>Review your borrowing options</small></span><span className="home-card-arrow" aria-hidden="true">→</span></Link>
      </section>}
      {error && <div className="err" role="alert">{error}</div>}
      {employee && <section className="card"><h2>Staff profile</h2><p>{employee.jobTitle} · {employee.branch}</p>
        <p className="balance">Salary: {money(employee.salary)}</p></section>}
      <section className="card">
        <div className="section-heading"><h2>Your accounts</h2><Link to="/accounts">Manage accounts</Link></div>
        {accounts.length === 0 && <p className="muted">No accounts yet. Open an account to get started.</p>}
        <div className="account-grid">{accounts.map((account) => <Link className="account-tile" key={account.id} to={`/accounts/${account.id}`}>
          <span className="badge">{sentenceCase(account.type)}</span><span className={`badge ${statusClass(account.status)}`}>{sentenceCase(account.status)}</span>
          <strong>{account.accountNumber}</strong>
          <span className="balance">{money(account.balance)}</span>
        </Link>)}</div>
      </section>
      <section className="card">
        <div className="section-heading"><h2>Notifications</h2>
          {notifications.some((item) => !item.read) && <button className="secondary" onClick={markRead}>Mark all read</button>}
        </div>
        {notifications.length === 0 ? <p className="muted">No notifications.</p> :
          <ul className="notification-list">{notifications.map((item) => <li key={item.id} className={item.read ? "read muted" : "unread"}>
            {!item.read && <span className="unread-dot" aria-label="Unread" />}
            <span>{item.message}<small>{when(item.createdAt)}</small></span></li>)}</ul>}
      </section>
    </>
  );
}