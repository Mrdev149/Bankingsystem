import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { money } from "../format";

export default function StaffPage() {
  const [staff, setStaff] = useState([]);
  const [selected, setSelected] = useState(null);
  const [title, setTitle] = useState("");
  const [salary, setSalary] = useState("");
  const [bonus, setBonus] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const load = useCallback(async () => {
    try { setStaff((await api.get("/api/staff")).data); }
    catch (e) { setError(errorMessage(e)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  function pick(employee) {
    setSelected(employee); setTitle(employee.jobTitle); setSalary(String(employee.salary));
    setBonus(""); setMessage(""); setError("");
  }

  async function promote(event) {
    event.preventDefault(); if (!selected) return;
    setError(""); setMessage("");
    try {
      await api.post(`/api/staff/${selected.id}/promote`, { newTitle: title, newSalary: salary, bonus: bonus || undefined });
      setMessage(`${selected.fullName} promoted.`); setSelected(null); await load();
    } catch (e) { setError(errorMessage(e)); }
  }

  return <><div className="page-header"><h1>Staff</h1></div>{error && <div className="err" role="alert">{error}</div>}{message && <div className="ok" role="status">{message}</div>}
    <section className="card table-wrap"><table><thead><tr><th>Name</th><th>Branch</th><th>Title</th><th className="numeric">Salary</th><th>Joined</th><th></th></tr></thead>
      <tbody>{staff.map((employee) => <tr key={employee.id}><td>{employee.fullName}</td><td>{employee.branch}</td><td>{employee.jobTitle}</td>
        <td className="numeric">{money(employee.salary)}</td><td>{employee.hiredOn}</td><td><button className="link" onClick={() => pick(employee)}>Promote</button></td></tr>)}</tbody>
    </table>{!staff.length && <p className="empty-state">No staff records found.</p>}</section>
    {selected && <form className="card form-card" onSubmit={promote}><h2>Promote {selected.fullName}</h2>
      <label className="field"><span>New title</span><input value={title} onChange={(event) => setTitle(event.target.value)} required maxLength={60} /></label>
      <label className="field"><span>New salary (INR)</span><input type="number" min="0.01" step="0.01" value={salary} onChange={(event) => setSalary(event.target.value)} required /></label>
      <label className="field"><span>Bonus (INR)</span><input type="number" min="0" step="0.01" value={bonus} onChange={(event) => setBonus(event.target.value)} /></label>
      <div className="row"><button>Save promotion</button><button type="button" className="secondary" onClick={() => setSelected(null)}>Cancel</button></div>
    </form>}
  </>;
}