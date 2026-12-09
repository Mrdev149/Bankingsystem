import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { money } from "../format";
import { sentenceCase, statusClass } from "../presentation";

export default function AccountsPage() {
  const { session } = useAuth();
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
    try { await api.post("/api/accounts", { type }); setMessage("Account opened."); await load(); }
    catch (e) { setError(errorMessage(e)); }
  }

  return (
    <>
      <div className="page-header"><h1>Accounts</h1></div>
      {error && <div className="err" role="alert">{error}</div>}{message && <div className="ok" role="status">{message}</div>}
      {session.role === "CUSTOMER" && <form className="card open-account-form" onSubmit={openAccount}>
        <label className="field" htmlFor="account-type"><span>Open an account</span><select id="account-type" value={type} onChange={(event) => setType(event.target.value)}>
          <option value="SAVINGS">Savings</option><option value="CHECKING">Checking</option>
        </select></label><button>Open account</button>
      </form>}
      <div className="account-grid">{accounts.map((account) => <Link className="account-tile" key={account.id} to={`/accounts/${account.id}`}>
        <span className="badge">{sentenceCase(account.type)}</span><span className={`badge ${statusClass(account.status)}`}>{sentenceCase(account.status)}</span>
        <strong>{account.accountNumber}</strong>
        <span className="balance">{money(account.balance)}</span>
      </Link>)}</div>
      {!accounts.length && <section className="card empty-state">No accounts yet.</section>}
    </>
  );
}