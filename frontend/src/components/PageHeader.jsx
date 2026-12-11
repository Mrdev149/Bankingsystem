import { Link } from "react-router-dom";

export default function PageHeader({ title, description }) {
  return (
    <header className="page-banner">
      <span className="page-banner-circle page-banner-circle-one" aria-hidden="true"></span>
      <span className="page-banner-circle page-banner-circle-two" aria-hidden="true"></span>
      <nav className="breadcrumbs" aria-label="Breadcrumb"><Link to="/home">Home</Link><span aria-hidden="true">/</span><span aria-current="page">{title}</span></nav>
      <h1>{title}</h1>
      <p>{description}</p>
    </header>
  );
}