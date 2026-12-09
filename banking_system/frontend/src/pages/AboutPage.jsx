import SiteFooter from "../components/SiteFooter";
import TopNav from "../components/TopNav";

const GITHUB_URL = "";

const technologies = ["Java", "Spring Boot", "React JS", "PostgreSQL", "JWT authentication"];

export default function AboutPage() {
  return (
    <div className="public-site">
      <TopNav />
      <main id="main" className="about-page">
        <article className="about-card">
          <h1>About this project</h1>
          <p>People's Bank is a portfolio project designed and built by Abhishek Singh using Java Spring Boot for the backend and React JS for the frontend, with a PostgreSQL database.</p>
          <div className="about-tech-tags" aria-label="Technologies used">
            {technologies.map((technology) => <span key={technology}>{technology}</span>)}
          </div>
          <p className="about-disclaimer">All data in this demo is fake, and this is not a real bank.</p>
          <p className="about-thanks">Thank you for visiting!</p>
          {GITHUB_URL && <a className="home-secondary-button about-github-link" href={GITHUB_URL} target="_blank" rel="noopener noreferrer">View the code on GitHub</a>}
        </article>
      </main>
      <SiteFooter />
    </div>
  );
}