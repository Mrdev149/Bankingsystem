import { Outlet } from "react-router-dom";
import WakeUpBanner from "./WakeUpBanner";
import TopNav from "./TopNav";
import SiteFooter from "./SiteFooter";

export default function Layout() {
  return (
    <div className="app-shell">
      <TopNav />
      <WakeUpBanner />
      <main id="main" className="page"><Outlet /></main>
      <SiteFooter />
    </div>
  );
}