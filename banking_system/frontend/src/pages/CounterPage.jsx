import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, errorMessage } from "../api/client";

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
  return <><div className="page-header"><h1>Cashier counter</h1></div><form className="card form-card" onSubmit={lookup}>
    <h2>Find a customer account</h2>
    <label className="field"><span>Account number</span><input value={number} onChange={(event) => setNumber(event.target.value)} required placeholder="e.g. 100000000001" /></label>
    {error && <div className="err" role="alert">{error}</div>}<button>Open account</button>
  </form></>;
}