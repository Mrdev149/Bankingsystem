import { Link } from "react-router-dom";
import { money } from "../format";
import { sentenceCase, statusClass } from "../presentation";

export default function AccountCard({ account }) {
  return (
    <Link className="account-card" to={`/accounts/${account.id}`}>
      <span className="account-card-header"><strong>{sentenceCase(account.type)} account</strong><span className={`badge ${statusClass(account.status)}`}>{sentenceCase(account.status)}</span></span>
      <span className="account-card-balance-label">Available balance</span>
      <strong className="account-card-balance">{money(account.balance)}</strong>
      <span className="account-card-number">Account number <strong>{account.accountNumber}</strong></span>
    </Link>
  );
}