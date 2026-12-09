import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { money, when } from "../format";
import { sentenceCase, signedMoney, statusClass } from "../presentation";

export default function AccountPage() {
  const { id } = useParams();
  const { session } = useAuth();
  const [account, setAccount] = useState(null);
  const [history, setHistory] = useState([]);
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [recipient, setRecipient] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const load = useCallback(async () => {
    try {
      const [accountResult, historyResult] = await Promise.all([
        api.get(`/api/accounts/${id}`), api.get("/api/transactions/history", { params: { accountId: id } }),
      ]);
      setAccount(accountResult.data); setHistory(historyResult.data);
    } catch (e) { setError(errorMessage(e)); }
  }, [id]);
  useEffect(() => { load(); }, [load]);

  async function cash(path, event) {
    event.preventDefault(); setError(""); setMessage("");
    try {
      await api.post(`/api/transactions/${path}`, {
        accountId: Number(id), amount, description: description || undefined, idempotencyKey: crypto.randomUUID(),
      });
      setMessage(path === "deposit" ? "Deposit completed." : "Withdrawal completed.");
      setAmount(""); await load();
    } catch (e) { setError(errorMessage(e)); }
  }

  async function transfer(event) {
    event.preventDefault(); setError(""); setMessage("");
    try {
      await api.post("/api/transactions/transfer", {
        fromAccountId: Number(id), toAccountNumber: recipient, amount,
        description: description || undefined, idempotencyKey: crypto.randomUUID(),
      });
      setMessage("Transfer completed."); setAmount(""); setRecipient(""); await load();
    } catch (e) { setError(errorMessage(e)); }
  }

  if (!account) return <><div className="page-header"><h1>Account details</h1></div>
    {error ? <div className="err" role="alert">{error}</div> : <div className="card empty-state">Loading account…</div>}</>;
  return (
    <>
      <div className="page-header"><div><p><Link to="/accounts">← All accounts</Link></p><h1>Account details</h1></div></div>
      <section className="card account-overview">
        <div><span className="badge">{sentenceCase(account.type)}</span> <span className={`badge ${statusClass(account.status)}`}>{sentenceCase(account.status)}</span>
          <h2 className="account-number">{account.accountNumber}</h2><p className="muted">Opened {when(account.createdAt)}</p></div>
        <p className="balance">{money(account.balance)}</p>
      </section>
      {error && <div className="err" role="alert">{error}</div>}{message && <div className="ok" role="status">{message}</div>}
      {(session.role === "CUSTOMER" || session.role === "CASHIER" || session.role === "MANAGER") && <div className="two-columns">
        <form className="card" onSubmit={(event) => cash("deposit", event)}>
          <h2>Deposit</h2><label className="field"><span>Amount (INR)</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
          <label className="field"><span>Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} maxLength={200} /></label>
          <button>Deposit</button>
        </form>
        <form className="card" onSubmit={transfer}>
          <h2>Transfer</h2><label className="field"><span>Recipient account number</span><input value={recipient} onChange={(event) => setRecipient(event.target.value)} required /></label>
          <label className="field"><span>Amount (INR)</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
          <label className="field"><span>Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} maxLength={200} /></label>
          <button>Transfer</button>
        </form>
        <form className="card" onSubmit={(event) => cash("withdraw", event)}>
          <h2>Withdraw</h2><label className="field"><span>Amount (INR)</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
          <label className="field"><span>Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} maxLength={200} /></label>
          <button className="danger">Withdraw</button>
        </form>
      </div>}
      <section className="card"><h2>Transaction history</h2>
        <div className="table-wrap"><table><thead><tr><th>When</th><th>Type</th><th>Direction</th><th className="numeric">Amount</th><th className="numeric">Balance</th><th>Description</th></tr></thead>
          <tbody>{history.map((item) => <tr key={`${item.reference}-${item.direction}`}>
            <td>{when(item.createdAt)}</td><td>{sentenceCase(item.type)}</td><td className={item.direction === "CREDIT" ? "credit" : "debit"}>{sentenceCase(item.direction)}</td>
            <td className={`numeric ${item.direction === "CREDIT" ? "credit" : "debit"}`}>{signedMoney(item.amount, item.direction)}</td><td className="numeric">{money(item.balanceAfter)}</td><td>{item.description}</td>
          </tr>)}</tbody></table></div>
        {!history.length && <p className="empty-state">No transactions yet.</p>}
      </section>
    </>
  );
}