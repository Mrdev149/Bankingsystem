import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money, when } from "../format";
import { sentenceCase, statusClass } from "../presentation";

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

  async function submit(event) {
    event.preventDefault(); setError("");
    try {
      await api.post("/api/loans", { loanType, principal, termMonths: Number(termMonths), purpose: purpose || undefined, disbursementAccountId: Number(accountId) });
      setPrincipal(""); setPurpose(""); await load();
    } catch (e) { setError(errorMessage(e)); }
  }

  return <><div className="page-header"><h1>Loans</h1></div>{error && <div className="err" role="alert">{error}</div>}
    <form className="card form-grid" onSubmit={submit}>
      <h2>Request a loan</h2>
      <label className="field"><span>Loan type</span><select value={loanType} onChange={(event) => setLoanType(event.target.value)}>
        <option value="HOME">{sentenceCase("HOME")}</option><option value="CAR">{sentenceCase("CAR")}</option><option value="PERSONAL">{sentenceCase("PERSONAL")}</option><option value="EDUCATION">{sentenceCase("EDUCATION")}</option></select></label>
      <label className="field"><span>Principal (INR)</span><input type="number" min="1000" step="0.01" value={principal} onChange={(event) => setPrincipal(event.target.value)} required /></label>
      <label className="field"><span>Term (months)</span><input type="number" min="6" max="360" value={termMonths} onChange={(event) => setTermMonths(event.target.value)} required /></label>
      <label className="field"><span>Disbursement account</span><select value={accountId} onChange={(event) => setAccountId(event.target.value)} required>
        {accounts.map((account) => <option key={account.id} value={account.id}>{account.accountNumber} · {sentenceCase(account.type)}</option>)}</select></label>
      <label className="field wide"><span>Purpose</span><input value={purpose} onChange={(event) => setPurpose(event.target.value)} maxLength={200} /></label>
      <button disabled={!accounts.length}>Submit request</button>
    </form>
    <section className="card"><h2>Your requests</h2><div className="table-wrap"><table>
      <thead><tr><th>Type</th><th className="numeric">Principal</th><th className="numeric">Term</th><th className="numeric">Rate</th><th className="numeric">Monthly payment</th><th>Status</th><th>Requested</th></tr></thead>
      <tbody>{loans.map((loan) => <tr key={loan.id}><td>{sentenceCase(loan.loanType)}</td><td className="numeric">{money(loan.principal)}</td><td className="numeric">{loan.termMonths} mo</td>
        <td className="numeric">{loan.interestRate}%</td><td className="numeric">{money(loan.monthlyPayment)}</td><td><span className={`badge ${statusClass(loan.status)}`}>{sentenceCase(loan.status)}</span></td><td>{when(loan.createdAt)}</td></tr>)}</tbody>
    </table></div>{!loans.length && <p className="empty-state">No loan requests yet.</p>}</section>
  </>;
}