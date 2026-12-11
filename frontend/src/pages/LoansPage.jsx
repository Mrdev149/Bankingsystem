import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money, when } from "../format";
import { sentenceCase, statusClass } from "../presentation";
import FloatField from "../components/FloatField";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

const loanChoices = [
  ["HOME", "Home", "8.50%", "home"],
  ["CAR", "Car", "9.50%", "car"],
  ["PERSONAL", "Personal", "12.00%", "person"],
  ["EDUCATION", "Education", "9.00%", "education"],
];

export default function LoansPage() {
  const [loans, setLoans] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [loanType, setLoanType] = useState("HOME");
  const [principal, setPrincipal] = useState("");
  const [termMonths, setTermMonths] = useState(120);
  const [purpose, setPurpose] = useState("");
  const [accountId, setAccountId] = useState("");
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    try {
      const [loansResult, accountsResult] = await Promise.all([api.get("/api/loans/mine"), api.get("/api/accounts")]);
      setLoans(loansResult.data); setAccounts(accountsResult.data);
      if (!accountId && accountsResult.data.length) setAccountId(String(accountsResult.data[0].id));
    } catch (e) { setError(errorMessage(e)); }
  }, [accountId]);
  useEffect(() => { load(); }, [load]);

  const selectedLoan = loanChoices.find(([value]) => value === loanType);

  async function submit(event) {
    event.preventDefault(); setError("");
    try {
      await api.post("/api/loans", { loanType, principal, termMonths: Number(termMonths), purpose: purpose || undefined, disbursementAccountId: Number(accountId) });
      setPrincipal(""); setPurpose(""); await load();
    } catch (e) { setError(errorMessage(e)); }
  }

  return <><PageHeader title="Loans" description="Explore lending options and track your loan requests." />
    {error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
    <div className="two-column-layout loan-request-layout">
      <form className="card loan-form-card" onSubmit={submit}>
        <h2>Request a loan</h2>
        <fieldset className="loan-choice-fieldset"><legend>Loan type</legend>
          <div className="loan-choice-grid">{loanChoices.map(([value, name, rate, icon]) => <label className="loan-choice" key={value}>
            <input type="radio" name="loan-type" value={value} checked={loanType === value} onChange={(event) => setLoanType(event.target.value)} />
            <span className="loan-choice-icon"><Icon name={icon} /></span><span className="loan-choice-copy"><strong>{name}</strong><small>{rate} p.a.</small></span>
          </label>)}</div>
        </fieldset>
        <FloatField label="Principal (INR)" icon="rupee" prefix="₹" type="number" min="1000" step="0.01" value={principal} onChange={(event) => setPrincipal(event.target.value)} required />
        <FloatField label="Term (months)" icon="calendar" type="number" min="6" max="360" value={termMonths} onChange={(event) => setTermMonths(event.target.value)} required />
        <label className="field"><span>Disbursement account</span><select value={accountId} onChange={(event) => setAccountId(event.target.value)} required>
          {accounts.map((account) => <option key={account.id} value={account.id}>{account.accountNumber} · {sentenceCase(account.type)}</option>)}</select></label>
        <FloatField label="Purpose" icon="building" value={purpose} onChange={(event) => setPurpose(event.target.value)} maxLength={200} />
        <button className="form-submit" disabled={!accounts.length}>Submit request</button>
      </form>
      <aside className="card summary-card loan-summary" aria-label="Your loan request">
        <span className="eyebrow">Request summary</span><h2>Your request</h2>
        <span className="loan-summary-icon"><Icon name={selectedLoan?.[3] ?? "loan"} /></span>
        <p className="loan-summary-type">{selectedLoan ? sentenceCase(selectedLoan[0]) : "Select a loan type"} loan</p>
        <div className="loan-rate-summary"><span>Interest rate</span><strong>{selectedLoan?.[2]} p.a.</strong></div>
        <p className="muted">The final terms are subject to approval.</p>
      </aside>
    </div>
    <section className="card loan-requests-card"><div className="section-heading"><h2>My loan requests</h2></div><div className="table-wrap"><table>
      <thead><tr><th>Type</th><th className="numeric">Principal</th><th className="numeric">Term</th><th className="numeric">Rate</th><th className="numeric">Monthly payment</th><th>Status</th><th>Requested</th></tr></thead>
      <tbody>{loans.map((loan) => <tr key={loan.id}><td>{sentenceCase(loan.loanType)}</td><td className="numeric">{money(loan.principal)}</td><td className="numeric">{loan.termMonths} mo</td>
        <td className="numeric">{loan.interestRate}%</td><td className="numeric">{money(loan.monthlyPayment)}</td><td><span className={`badge ${statusClass(loan.status)}`}>{sentenceCase(loan.status)}</span></td><td>{when(loan.createdAt)}</td></tr>)}</tbody>
    </table></div>{!loans.length && <div className="empty-state"><span className="empty-state-icon"><Icon name="loan" /></span><p>No loan requests yet.</p></div>}</section>
  </>;
}