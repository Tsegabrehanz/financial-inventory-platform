import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend,
} from "recharts";
import { getDashboard, ApiError } from "../api";
import { useRealtimeUpdates } from "../hooks/useRealtimeUpdates";
import { money } from "../currency";

// Reshapes the backend's flat [{category, type, currency, total}, ...]
// list into one row per category (per currency, since mixing currencies
// in one bar would be meaningless) with separate income/expense columns,
// the shape recharts' <Bar> series expect.
function toChartData(categoryTotals, currency) {
  const byCategory = {};
  for (const row of categoryTotals) {
    if (row.currency !== currency) continue;
    if (!byCategory[row.category]) {
      byCategory[row.category] = { category: row.category, INCOME: 0, EXPENSE: 0 };
    }
    byCategory[row.category][row.type] = Number(row.total);
  }
  return Object.values(byCategory);
}

export default function Dashboard() {
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState(null);
  const [lastUpdate, setLastUpdate] = useState(null);
  const [chartCurrency, setChartCurrency] = useState(null);

  const reload = useCallback(() => {
    getDashboard()
      .then((data) => {
        setSummary(data);
        if (!chartCurrency && data.last30DaysByCurrency.length > 0) {
          setChartCurrency(data.last30DaysByCurrency[0].currency);
        }
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load dashboard."));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    reload();
  }, [reload]);

  useRealtimeUpdates(() => {
    setLastUpdate(new Date());
    reload();
  });

  if (error) return <div className="error-banner">{error}</div>;
  if (!summary) return <p className="muted">Loading...</p>;

  const currencies = summary.last30DaysByCurrency.map((c) => c.currency);
  const activeCurrency = chartCurrency || currencies[0] || "EUR";
  const chartData = toChartData(summary.categoryTotals, activeCurrency);

  return (
    <>
      <h1 className="page-title">
        Dashboard
        {lastUpdate && (
          <span style={{ fontSize: 13, fontWeight: 400, marginLeft: 14 }} className="muted">
            <span className="live-dot" />
            live &middot; updated {lastUpdate.toLocaleTimeString()}
          </span>
        )}
      </h1>

      <div className="stat-grid">
        <div className="stat-card">
          <div className="label">Total Items</div>
          <div className="value">{summary.totalItemCount}</div>
        </div>
        <div className={`stat-card ${summary.lowStockItemCount > 0 ? "alert" : ""}`}>
          <div className="label">Low Stock Alerts</div>
          <div className="value">{summary.lowStockItemCount}</div>
        </div>
        <div className={`stat-card ${summary.pendingApprovalCount > 0 ? "alert" : ""}`}>
          <div className="label">Pending Approvals</div>
          <div className="value">{summary.pendingApprovalCount}</div>
        </div>
        {summary.inventoryValueByCurrency.map((v) => (
          <div className="stat-card" key={v.currency}>
            <div className="label">Inventory Value ({v.currency})</div>
            <div className="value">{money(v.totalValue, v.currency)}</div>
          </div>
        ))}
      </div>

      {summary.last30DaysByCurrency.length === 0 && (
        <p className="muted">No approved transactions in the last 30 days yet.</p>
      )}

      {summary.last30DaysByCurrency.map((c) => (
        <div className="stat-grid" key={c.currency}>
          <div className="stat-card positive">
            <div className="label">Income {c.currency} (30d)</div>
            <div className="value">{money(c.income, c.currency)}</div>
          </div>
          <div className="stat-card negative">
            <div className="label">Expense {c.currency} (30d)</div>
            <div className="value">{money(c.expense, c.currency)}</div>
          </div>
          <div className={`stat-card ${c.net >= 0 ? "positive" : "negative"}`}>
            <div className="label">Net {c.currency} (30d)</div>
            <div className="value">{money(c.net, c.currency)}</div>
          </div>
        </div>
      ))}

      <div className="grid-2">
        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3 style={{ marginTop: 0 }}>Income vs. Expense by Category (30d)</h3>
            {currencies.length > 1 && (
              <select value={activeCurrency} onChange={(e) => setChartCurrency(e.target.value)} style={{ height: 32 }}>
                {currencies.map((c) => <option key={c} value={c}>{c}</option>)}
              </select>
            )}
          </div>
          {chartData.length === 0 && <p className="muted">No transactions in the last 30 days.</p>}
          {chartData.length > 0 && (
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eee" />
                <XAxis dataKey="category" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip formatter={(value) => money(value, activeCurrency)} />
                <Legend />
                <Bar dataKey="INCOME" fill="#1e7a4c" name="Income" />
                <Bar dataKey="EXPENSE" fill="#b3261e" name="Expense" />
              </BarChart>
            </ResponsiveContainer>
          )}
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Low Stock Alerts</h3>
          {summary.lowStockItems.length === 0 && <p className="muted">Nothing below its reorder threshold.</p>}
          {summary.lowStockItems.length > 0 && (
            <table className="data">
              <thead>
                <tr><th>Item</th><th>On hand</th><th>Threshold</th></tr>
              </thead>
              <tbody>
                {summary.lowStockItems.map((item) => (
                  <tr key={item.id}>
                    <td><Link to={`/inventory/${item.id}`}>{item.name}</Link></td>
                    <td><span className="badge low-stock">{item.quantityOnHand}</span></td>
                    <td>{item.reorderThreshold}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Recent Transactions</h3>
          <table className="data">
            <thead>
              <tr><th>Type</th><th>Category</th><th>Amount</th><th>Status</th><th>By</th></tr>
            </thead>
            <tbody>
              {summary.recentTransactions.map((t) => (
                <tr key={t.id}>
                  <td><span className={`badge type-${t.type}`}>{t.type}</span></td>
                  <td>{t.category}</td>
                  <td>{money(t.amount, t.currency)}</td>
                  <td><span className={`badge status-${t.status}`}>{t.status.replace("_", " ")}</span></td>
                  <td className="muted">{t.performedByUsername}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Recent Stock Movements</h3>
          <table className="data">
            <thead>
              <tr><th>Item</th><th>Type</th><th>Qty</th><th>By</th></tr>
            </thead>
            <tbody>
              {summary.recentMovements.map((m) => (
                <tr key={m.id}>
                  <td><Link to={`/inventory/${m.itemId}`}>{m.itemName}</Link></td>
                  <td><span className={`badge type-${m.type}`}>{m.type}</span></td>
                  <td>{m.quantity}</td>
                  <td className="muted">{m.performedByUsername}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}
