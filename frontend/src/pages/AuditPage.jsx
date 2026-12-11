import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "../api/client";
import { when } from "../format";
import { sentenceCase } from "../presentation";
import Icon from "../components/Icons";
import PageHeader from "../components/PageHeader";

export default function AuditPage() {
  const [entries, setEntries] = useState([]);
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    try { setEntries((await api.get("/api/audit")).data); }
    catch (e) { setError(errorMessage(e)); }
  }, []);
  useEffect(() => { load(); }, [load]);
  return <><PageHeader title="Audit log" description="A record of operational activity across the banking demo." />{error && <div className="err field-error" role="alert"><Icon name="shield" />{error}</div>}
    <section className="card table-wrap"><table><thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
      <tbody>{entries.map((entry) => <tr key={entry.id}><td>{when(entry.createdAt)}</td><td>{entry.actor}</td><td>{sentenceCase(entry.action)}</td>
        <td>{sentenceCase(entry.entity)} {entry.entityId}</td><td>{entry.details}</td></tr>)}</tbody></table>
      {!entries.length && <div className="empty-state"><span className="empty-state-icon"><Icon name="audit" /></span><p>No audit entries yet.</p></div>}</section>
  </>;
}