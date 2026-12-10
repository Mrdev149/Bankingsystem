import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";
import AccountCard from "../components/AccountCard";

export default function AccountsPage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [accounts, setAccounts] = useState([]);
  const [type, setType] = useState("SAVINGS");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const load = useCallback(async () => {
    try { setAccounts((await api.get("/api/accounts")).data); }
    catch (e) { setError(errorMessage(e)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function openAccount(event) {
    event.preventDefault(); setError(""); setMessage("");
    if (type === "FIXED_DEPOSIT") {
      navigate("/fixed-deposits");
      return;
    }
    try { await api.post("/api/accounts", { type }); setMessage("Account opened."); await load(); }
    catch (e) { setError(errorMessage(e)); }
  }

  return (
    <>
      <PageHeader title="Accounts" description="Manage your accounts and see each balance at a glance." />
      {error && <div className="err" role="alert">{error}</div>}{message && <div className="ok" role="status">{message}</div>}
      {session.role === "CUSTOMER" && <form className="account-open-tile" onSubmit={openAccount}>
        <div className="account-open-heading"><span className="home-icon"><Icon name="wallet" /></span><div><h2>Open a new account</h2><p>Choose an account for your everyday banking.</p></div></div>
        <label className="field" htmlFor="account-type"><span>Account type</span><select id="account-type" value={type} onChange={(event) => setType(event.target.value)}>
          <option value="SAVINGS">Savings</option><option value="CHECKING">Checking</option><option value="FIXED_DEPOSIT">Fixed deposit</option>
        </select></label><button>{type === "FIXED_DEPOSIT" ? "Continue to fixed deposit" : "Open account"}</button>
      </form>}
      <div className="account-grid">{accounts.map((account) => <AccountCard account={account} key={account.id} />)}</div>
      {!accounts.length && <section className="card empty-state"><span className="empty-state-icon"><Icon name="wallet" /></span><p>No accounts yet.</p></section>}
    </>
  );
}