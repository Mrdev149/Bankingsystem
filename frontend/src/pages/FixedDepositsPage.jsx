import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money } from "../format";
import { sentenceCase, statusClass } from "../presentation";
import FloatField from "../components/FloatField";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

const terms = [6, 12, 24, 36, 60];

function displayDate(value) {
  return value ? new Date(`${value}T00:00:00`).toLocaleDateString() : "—";
}

export default function FixedDepositsPage() {
  const [deposits, setDeposits] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [accountId, setAccountId] = useState("");
  const [principal, setPrincipal] = useState("");
  const [termMonths, setTermMonths] = useState("12");
  const [confirmed, setConfirmed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const load = useCallback(async () => {
    try {
      const [depositResult, accountResult] = await Promise.all([
        api.get("/api/fixed-deposits"), api.get("/api/accounts"),
      ]);
      setDeposits(depositResult.data);
      const activeAccounts = accountResult.data.filter((account) => account.status === "ACTIVE");
      setAccounts(activeAccounts);
      if (!activeAccounts.some((account) => String(account.id) === accountId)) {
        setAccountId(activeAccounts.length ? String(activeAccounts[0].id) : "");
      }
    } catch (e) {
      setError(errorMessage(e));
    }
  }, [accountId]);

  useEffect(() => { load(); }, [load]);


  async function submit(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    setBusy(true);
    try {
      const result = await api.post("/api/fixed-deposits", {
        sourceAccountId: Number(accountId), principal, termMonths: Number(termMonths),
        idempotencyKey: crypto.randomUUID(),
      });
      setPrincipal("");
      setConfirmed(false);
      setMessage(`Fixed deposit opened. Estimated maturity value: ${money(result.data.maturityAmount)} on ${displayDate(result.data.maturityDate)}.`);
      await load();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  async function redeem(deposit) {
    if (!window.confirm(`Redeem fixed deposit #${deposit.id} and credit ${money(deposit.maturityAmount)} to its source account?`)) return;
    setError("");
    setMessage("");
    setBusy(true);
    try {
      const result = await api.post(`/api/fixed-deposits/${deposit.id}/redeem`);
      setMessage(`${money(result.data.maturityAmount)} has been credited to the source account.`);
      await load();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  return <>
    <PageHeader title="Fixed deposits" description="Set money aside for a fixed term and redeem it with interest at maturity." />
    {error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
    {message && <div className="transfer-confirmation" role="status"><span className="confirmation-icon"><Icon name="check" /></span><div><strong>{message}</strong><p>Your fixed deposit activity is recorded in your account history.</p></div></div>}
    <div className="two-column-layout transfer-layout">
      <form className="card loan-form-card fixed-deposit-form" onSubmit={submit}>
        <h2>Open a fixed deposit</h2>
        <label className="field"><span>Fund from account</span><select value={accountId} onChange={(event) => setAccountId(event.target.value)} required>
          {accounts.map((account) => <option key={account.id} value={account.id}>{sentenceCase(account.type)} · {account.accountNumber} · {money(account.balance)}</option>)}
        </select></label>
        <FloatField label="Deposit amount (INR)" icon="rupee" prefix="₹" type="number" min="1000" step="0.01" value={principal} onChange={(event) => setPrincipal(event.target.value)} required />
        <label className="field"><span>Term</span><select value={termMonths} onChange={(event) => setTermMonths(event.target.value)}>
          {terms.map((months) => <option key={months} value={months}>{months} months</option>)}
        </select></label>
        <label className="fixed-deposit-consent"><input type="checkbox" checked={confirmed} onChange={(event) => setConfirmed(event.target.checked)} required />
          <span>I understand the deposit is locked until maturity and cannot be redeemed early in this demo.</span>
        </label>
        <button className="form-submit" disabled={busy || !accounts.length || !confirmed}>{busy ? "Processing…" : "Open fixed deposit"}</button>
        {!accounts.length && <p className="muted">Open an active account before creating a fixed deposit.</p>}
      </form>
      <aside className="card summary-card loan-summary" aria-label="Fixed deposit terms">
        <span className="eyebrow">Demo fixed-deposit terms</span><h2>Earn a fixed return</h2>
        <span className="loan-summary-icon"><Icon name="lock" /></span>
        <p className="loan-summary-type">6.50% p.a.</p>
        <div className="loan-rate-summary"><span>Interest method</span><strong>Simple interest</strong></div>
        <p className="muted">Terms from 6 to 60 months. Interest and maturity value are estimates calculated when you open the deposit. Funds and interest are credited to the source account at maturity.</p>
      </aside>
    </div>
    <section className="card loan-requests-card fixed-deposits-list"><div className="section-heading"><h2>My fixed deposits</h2></div><div className="table-wrap"><table>
      <thead><tr><th>Deposit</th><th className="numeric">Principal</th><th className="numeric">Rate</th><th className="numeric">Term</th><th>Maturity date</th><th className="numeric">Interest</th><th className="numeric">Maturity value</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>{deposits.map((deposit) => <tr key={deposit.id}>
        <td>#{deposit.id}</td><td className="numeric">{money(deposit.principal)}</td><td className="numeric">{deposit.annualInterestRate}%</td>
        <td className="numeric">{deposit.termMonths} mo</td><td>{displayDate(deposit.maturityDate)}</td>
        <td className="numeric">{money(deposit.interestAmount)}</td><td className="numeric">{money(deposit.maturityAmount)}</td>
        <td><span className={`badge ${statusClass(deposit.status)}`}>{sentenceCase(deposit.status)}</span></td>
        <td>{deposit.status === "MATURED" ? <button type="button" className="secondary fixed-deposit-redeem" disabled={busy} onClick={() => redeem(deposit)}>Redeem</button> : "—"}</td>
      </tr>)}</tbody>
    </table></div>{!deposits.length && <div className="empty-state"><span className="empty-state-icon"><Icon name="lock" /></span><p>No fixed deposits yet.</p></div>}</section>
  </>;
}