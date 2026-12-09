import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money } from "../format";
import { sentenceCase } from "../presentation";
import FloatField from "../components/FloatField";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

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

  const selectedAccount = accounts.find((account) => String(account.id) === fromAccountId);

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

  return <><PageHeader title="Transfer money" description="Send money securely to another account." />
    {error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
    {message && <div className="transfer-confirmation" role="status"><span className="confirmation-icon"><Icon name="check" /></span><div><strong>{message}</strong><p>Your transfer has been recorded. You can review it in account transaction history.</p></div></div>}
    <div className="two-column-layout transfer-layout">
      <form className="card transfer-form" onSubmit={submit}>
        <h2>Make a transfer</h2>
        <section className="form-section"><h3>From account</h3>
          <label className="field"><span>Select account</span><select value={fromAccountId} onChange={(event) => setFromAccountId(event.target.value)} required>
            {accounts.map((account) => <option key={account.id} value={account.id}>{sentenceCase(account.type)} · {account.accountNumber}</option>)}
          </select></label>
        </section>
        <section className="form-section"><h3>Beneficiary</h3>
          <FloatField label="Recipient account number" icon="building" value={toAccountNumber} onChange={(event) => setToAccountNumber(event.target.value)} required />
        </section>
        <section className="form-section"><h3>Amount</h3>
          <FloatField label="Amount (INR)" icon="rupee" prefix="₹" type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required />
          <FloatField label="Description" icon="person" value={description} onChange={(event) => setDescription(event.target.value)} maxLength={200} />
        </section>
        <button className="form-submit" disabled={!accounts.length}>Transfer</button>
      </form>
      <aside className="card summary-card" aria-label="Transfer summary">
        <span className="eyebrow">Review before sending</span><h2>Transfer summary</h2>
        <dl className="summary-list"><div><dt>From</dt><dd>{selectedAccount ? `${sentenceCase(selectedAccount.type)} · ${selectedAccount.accountNumber}` : "Select an account"}</dd></div>
          <div><dt>To</dt><dd>{toAccountNumber || "Recipient account number"}</dd></div>
          <div><dt>Amount</dt><dd className="summary-amount">{amount ? money(amount) : "—"}</dd></div>
          <div><dt>Note</dt><dd>{description || "—"}</dd></div>
        </dl>
        <div className="summary-divider"></div><h3>Before you send</h3>
        <ul className="info-list"><li>Check the recipient account number carefully.</li><li>Transfers are instant in this demo.</li></ul>
      </aside>
    </div>
  </>;
}