import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { sentenceCase } from "../presentation";

export default function TransferPage() {
  const [accounts, setAccounts] = useState([]);
  const [fromAccountId, setFromAccountId] = useState("");
  const [toAccountNumber, setToAccountNumber] = useState("");
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const load = useCallback(async () => {
    try { const result = await api.get("/api/accounts"); setAccounts(result.data); if (!fromAccountId && result.data.length) setFromAccountId(String(result.data[0].id)); }
    catch (e) { setError(errorMessage(e)); }
  }, [fromAccountId]);
  useEffect(() => { load(); }, [load]);

  async function submit(event) {
    event.preventDefault(); setError(""); setMessage("");
    try {
      await api.post("/api/transactions/transfer", {
        fromAccountId: Number(fromAccountId), toAccountNumber, amount,
        description: description || undefined, idempotencyKey: crypto.randomUUID(),
      });
      setMessage("Transfer completed."); setAmount(""); setToAccountNumber("");
    } catch (e) { setError(errorMessage(e)); }
  }

  return <><div className="page-header"><h1>Transfer money</h1></div>{error && <div className="err" role="alert">{error}</div>}{message && <div className="ok" role="status">{message}</div>}
    <form className="card form-card" onSubmit={submit}>
      <label className="field"><span>From account</span><select value={fromAccountId} onChange={(event) => setFromAccountId(event.target.value)} required>
        {accounts.map((account) => <option key={account.id} value={account.id}>{sentenceCase(account.type)} · {account.accountNumber}</option>)}
      </select></label>
      <label className="field"><span>Recipient account number</span><input value={toAccountNumber} onChange={(event) => setToAccountNumber(event.target.value)} required /></label>
      <label className="field"><span>Amount (INR)</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
      <label className="field"><span>Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} maxLength={200} /></label>
      <button disabled={!accounts.length}>Transfer</button>
    </form>
  </>;
}