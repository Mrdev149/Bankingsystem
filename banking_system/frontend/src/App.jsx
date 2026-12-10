import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth/AuthContext";
import Layout from "./components/Layout";
import ProtectedRoute from "./components/ProtectedRoute";
import AboutPage from "./pages/AboutPage";
import AccountPage from "./pages/AccountPage";
import AccountsPage from "./pages/AccountsPage";
import ApprovalsPage from "./pages/ApprovalsPage";
import AuditPage from "./pages/AuditPage";
import CounterPage from "./pages/CounterPage";
import DashboardPage from "./pages/DashboardPage";
import FixedDepositsPage from "./pages/FixedDepositsPage";
import HomePage from "./pages/HomePage";
import LoansPage from "./pages/LoansPage";
import LoginPage from "./pages/LoginPage";
import StaffPage from "./pages/StaffPage";
import TransferPage from "./pages/TransferPage";
import AssistantWidget from "./ai/AssistantWidget";

export default function App() {
  const { session } = useAuth();
  return (
    <>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/home" element={<HomePage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/" element={session ? <Layout /> : <Navigate to="/home" replace />}>
          <Route index element={<DashboardPage />} />
        </Route>
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route path="accounts" element={<AccountsPage />} />
            <Route path="accounts/:id" element={<AccountPage />} />
            <Route path="transfer" element={<TransferPage />} />
            <Route path="fixed-deposits" element={session?.role === "CUSTOMER"
              ? <FixedDepositsPage /> : <Navigate to="/" replace />} />
            <Route path="loans" element={<LoansPage />} />
            <Route path="approvals" element={<ApprovalsPage />} />
            <Route path="staff" element={<StaffPage />} />
            <Route path="counter" element={<CounterPage />} />
            <Route path="audit" element={<AuditPage />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to={session ? "/" : "/login"} replace />} />
      </Routes>
      <AssistantWidget key={session?.username ?? "guest"} />
    </>
  );
}