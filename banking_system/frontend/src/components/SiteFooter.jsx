import { Link } from "react-router-dom";
import Icon from "./Icons";

const contacts = [
  ["Customer care", "1800-000-0101"],
  ["Loans helpdesk", "1800-000-0102"],
  ["Account support", "1800-000-0103"],
];

export default function SiteFooter() {
  return (
    <footer className="public-footer">
      <div className="public-footer-inner">
        <div><Link className="footer-brand" to="/home"><span className="brand-mark"><Icon name="bank" /></span><strong>People's Bank</strong></Link>
          <p>Portfolio project. All data is fake. This is not a real bank.</p></div>
        <div className="footer-contacts" aria-label="Contact information">
          {contacts.map(([label, number]) => <p key={label}><span>{label}</span><strong>{number}</strong></p>)}
        </div>
      </div>
    </footer>
  );
}