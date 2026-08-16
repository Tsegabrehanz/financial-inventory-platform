import { Link, Navigate, Route, Routes, useNavigate } from "react-router-dom";
import { getCurrentUser, isLoggedIn, logout } from "./api";
import Login from "./pages/Login.jsx";
import Dashboard from "./pages/Dashboard.jsx";
import Inventory from "./pages/Inventory.jsx";
import InventoryDetail from "./pages/InventoryDetail.jsx";
import Transactions from "./pages/Transactions.jsx";
import Users from "./pages/Users.jsx";
import Account from "./pages/Account.jsx";

// App
//
// Responsibility: top-level layout (nav bar, footer) and route table.
// Route guarding only checks whether a token exists locally, not
// whether it's still valid server-side - a stale/expired token surfaces
// as a 401 on the next API call, which api.js already handles by
// clearing the session and surfacing an error.
function RequireAuth({ children }) {
  if (!isLoggedIn()) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function TopNav() {
  const navigate = useNavigate();
  const user = getCurrentUser();
  const isSuperAdmin = user?.role === "SUPER_ADMIN";

  function handleLogout() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <div className="top-nav">
      <div className="brand">Financial &amp; Inventory Management</div>
      <div style={{ display: "flex", alignItems: "center" }}>
        <nav>
          <Link to="/dashboard">Dashboard</Link>
          <Link to="/inventory">Inventory</Link>
          <Link to="/transactions">Transactions</Link>
          {isSuperAdmin && <Link to="/users">Users</Link>}
          <Link to="/account">My Account</Link>
        </nav>
        {user && <span className="role-badge">{user.username} &middot; {user.role}</span>}
        <button className="logout" onClick={handleLogout}>Log out</button>
      </div>
    </div>
  );
}

function Footer() {
  return (
    <footer className="app-footer">
      Financial &amp; Inventory Management Platform &middot; Developed by Tsegabrehan
    </footer>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        path="/*"
        element={
          <RequireAuth>
            <div className="app-shell">
              <TopNav />
              <div className="page">
                <Routes>
                  <Route path="/" element={<Navigate to="/dashboard" replace />} />
                  <Route path="/dashboard" element={<Dashboard />} />
                  <Route path="/inventory" element={<Inventory />} />
                  <Route path="/inventory/:id" element={<InventoryDetail />} />
                  <Route path="/transactions" element={<Transactions />} />
                  <Route path="/users" element={<Users />} />
                  <Route path="/account" element={<Account />} />
                </Routes>
              </div>
              <Footer />
            </div>
          </RequireAuth>
        }
      />
    </Routes>
  );
}
