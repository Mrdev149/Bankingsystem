import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import FloatField from "../components/FloatField";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

export default function CounterPage() {
  const [number, setNumber] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();
  async function lookup(event) {
    event.preventDefault(); setError("");
    try {
      const result = await api.get("/api/accounts/lookup", { params: { number: number.trim() } });
      navigate(`/accounts/${result.data.id}`);
    } catch (e) { setError(errorMessage(e)); }
  }
  return <><PageHeader title="Cashier counter" description="Find a customer account to assist with a banking request." />
    <div className="two-column-layout counter-layout"><form className="card form-card" onSubmit={lookup}>
      <h2>Find a customer account</h2>
      <FloatField label="Account number" icon="building" value={number} onChange={(event) => setNumber(event.target.value)} required placeholder="e.g. 100000000001" />
      {error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}<button className="form-submit">Open account</button>
    </form>
    <aside className="card summary-card counter-info"><span className="summary-icon"><Icon name="shield" /></span><h2>Secure account lookup</h2><p>Enter the account number provided by the customer. Account details are available to authorised staff.</p></aside></div>
  </>;
}