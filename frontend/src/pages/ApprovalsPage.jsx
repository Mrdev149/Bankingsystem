import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money, when } from "../format";
import { sentenceCase } from "../presentation";
import FloatField from "../components/FloatField";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

export default function ApprovalsPage() {
  const [loans, setLoans] = useState([]);
  const [notes, setNotes] = useState({});
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    try { setLoans((await api.get("/api/loans/pending")).data); }
    catch (e) { setError(errorMessage(e)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function decide(id, approve) {
    setError("");
    try { await api.post(`/api/loans/${id}/decision`, { approve, note: notes[id] || undefined }); await load(); }
    catch (e) { setError(errorMessage(e)); }
  }

  return <><PageHeader title="Pending loan requests" description="Review applications and record an approval decision." />{error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
    {!loans.length && <div className="card empty-state"><span className="empty-state-icon"><Icon name="approvals" /></span><p>No pending requests.</p></div>}
    {loans.map((loan) => <section className="card approval-card" key={loan.id}>
      <div className="section-heading"><h2>{loan.applicantName}</h2><span className="badge status-warning">Pending</span></div>
      <p>{sentenceCase(loan.loanType)} · <span className="money">{money(loan.principal)}</span> over {loan.termMonths} months</p>
      <p className="muted">{loan.interestRate}% p.a. · EMI <span className="money">{money(loan.monthlyPayment)}</span> · requested {when(loan.createdAt)}{loan.purpose && ` · ${loan.purpose}`}</p>
      <div className="approval-actions"><FloatField label="Note (optional)" icon="person" aria-label="Note (optional)" placeholder="Note (optional)" value={notes[loan.id] ?? ""} onChange={(event) => setNotes({ ...notes, [loan.id]: event.target.value })} />
        <button onClick={() => decide(loan.id, true)}>Approve</button><button className="danger" onClick={() => decide(loan.id, false)}>Reject</button></div>
    </section>)}
  </>;
}