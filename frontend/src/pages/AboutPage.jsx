import SiteFooter from "../components/SiteFooter";
import TopNav from "../components/TopNav";

export default function AboutPage() {
  return (
    <div className="public-site">
      <TopNav />
      <main id="main" className="about-page">
        <section className="login-hero about-hero" aria-labelledby="about-title">
          <span className="login-orb login-orb-one" aria-hidden="true"></span><span className="login-orb login-orb-two" aria-hidden="true"></span>
          <div className="login-hero-inner">
            <div className="login-welcome about-welcome">
              <span className="login-greeting">Hello!</span>
              <h1 id="about-title">About this project</h1>
              <p>People's Bank is a portfolio project designed and built by Abhishek Singh using Java Spring Boot for the backend and React JS for the frontend, with a PostgreSQL database.</p>
              <p>Connect with me on <a href="https://www.linkedin.com/in/abhishek1492004/" target="_blank" rel="noopener noreferrer">LinkedIn</a> or <a href="mailto:abhisheks1492004@gmail.com">email me</a>.</p>
            </div>
          </div>
          <svg className="login-wave" viewBox="0 0 1440 120" preserveAspectRatio="none" aria-hidden="true"><path d="M0 50C260 120 450 8 730 55s440 65 710-5v70H0Z" /></svg>
        </section>
      </main>
      <SiteFooter />
    </div>
  );
}