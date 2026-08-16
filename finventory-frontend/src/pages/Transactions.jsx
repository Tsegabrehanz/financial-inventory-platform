import { useEffect, useState } from "react";
import {
  approveTransaction, createTransaction, downloadTransactionsReport, getCurrentUser,
  importTransactionsCsv, listInventory, listTransactions, rejectTransaction, voidTransaction, ApiError,
} from "../api";
import { useRealtimeUpdates } from "../hooks/useRealtimeUpdates";
import { money, CURRENCIES } from "../currency";

export default function Transactions() {
  const [transactions, setTransactions] = useState(null);
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [voidingId, setVoidingId] = useState(null);
  const user = getCurrentUser();
  const canImport = user?.role === "ADMIN" || user?.role === "SUPER_ADMIN";
  const canApprove = user?.role === "ADMIN" || user?.role === "SUPER_ADMIN";
  const canVoid = user?.role === "ADMIN" || user?.role === "SUPER_ADMIN";

  function reload() {
    listTransactions()
      .then(setTransactions)
      .catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load transactions."));
  }

  useEffect(() => {
    reload();
    listInventory().then(setItems).catch(() => {});
  }, []);
  useRealtimeUpdates(() => reload());

  async function handleDecision(id, approve) {
    setError(null);
    try {
      if (approve) {
        await approveTransaction(id);
      } else {
        await rejectTransaction(id);
      }
      reload();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to record decision.");
    }
  }

  async function handleVoidConfirm(id, reason) {
    setError(null);
    try {
      await voidTransaction(id, reason);
      setVoidingId(null);
      reload();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to void transaction.");
    }
  }

  return (
    <>
      <h1 className="page-title">Transactions</h1>
      {error && <div className="error-banner">{error}</div>}

      <div style={{ marginBottom: 16, display: "flex", gap: 10, flexWrap: "wrap" }}>
        <button className="primary" onClick={() => setShowForm((v) => !v)}>
          {showForm ? "Cancel" : "+ New Transaction"}
        </button>
        <button className="primary" onClick={downloadTransactionsReport}>Download CSV Report</button>
      </div>

      {canImport && <CsvImportBox onImported={reload} />}

      {showForm && <NewTransactionForm items={items} onCreated={() => { setShowForm(false); reload(); }} />}

      <div className="card">
        {transactions === null && !error && <p className="muted">Loading...</p>}
        {transactions && transactions.length === 0 && <p className="muted">No transactions yet.</p>}
        {transactions && transactions.length > 0 && (
          <table className="data">
            <thead>
              <tr>
                <th>When</th><th>Type</th><th>Category</th><th>Amount</th>
                <th>Related item</th><th>By</th><th>Status</th><th></th>
              </tr>
            </thead>
            <tbody>
              {transactions.map((t) => {
                const isOwnTransaction = user?.userId === t.performedByUserId;
                const canDecideThis = canApprove && t.status === "PENDING_APPROVAL" && !isOwnTransaction;
                const canVoidThis = canVoid && t.status === "APPROVED";
                return (
                  <tr key={t.id}>
                    <td className="muted">{new Date(t.timestamp).toLocaleString()}</td>
                    <td><span className={`badge type-${t.type}`}>{t.type}</span></td>
                    <td>{t.category}</td>
                    <td>{money(t.amount, t.currency)}</td>
                    <td className="muted">{t.relatedItemName || "-"}</td>
                    <td className="muted">{t.performedByUsername}</td>
                    <td>
                      <span className={`badge status-${t.status}`}>{t.status.replace("_", " ")}</span>
                      {t.status === "VOIDED" && t.voidReason && (
                        <div className="muted" style={{ fontSize: 11, marginTop: 2 }}>Reason: {t.voidReason}</div>
                      )}
                    </td>
                    <td>
                      {canDecideThis && (
                        <div style={{ display: "flex", gap: 6 }}>
                          <button className="primary" onClick={() => handleDecision(t.id, true)}>Approve</button>
                          <button className="secondary" onClick={() => handleDecision(t.id, false)}>Reject</button>
                        </div>
                      )}
                      {t.status === "PENDING_APPROVAL" && isOwnTransaction && (
                        <span className="muted" style={{ fontSize: 12 }}>Awaiting another approver</span>
                      )}
                      {canVoidThis && voidingId !== t.id && (
                        <button className="secondary" onClick={() => setVoidingId(t.id)}>Void</button>
                      )}
                      {voidingId === t.id && (
                        <VoidConfirm onConfirm={(reason) => handleVoidConfirm(t.id, reason)} onCancel={() => setVoidingId(null)} />
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}

function VoidConfirm({ onConfirm, onCancel }) {
  const [reason, setReason] = useState("");
  return (
    <div style={{ display: "flex", gap: 6, marginTop: 6 }}>
      <input
        placeholder="Reason (required)"
        value={reason}
        onChange={(e) => setReason(e.target.value)}
        style={{ fontSize: 12, padding: "6px 8px", border: "1.5px solid var(--border)", borderRadius: 6 }}
      />
      <button
        className="secondary"
        disabled={!reason.trim()}
        onClick={() => onConfirm(reason.trim())}
      >
        Confirm void
      </button>
      <button className="primary" onClick={onCancel}>Cancel</button>
    </div>
  );
}

function CsvImportBox({ onImported }) {
  const [file, setFile] = useState(null);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleImport() {
    if (!file) return;
    setError(null);
    setResult(null);
    setSubmitting(true);
    try {
      const res = await importTransactionsCsv(file);
      setResult(res);
      onImported();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Import failed.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="card" style={{ marginBottom: 20 }}>
      <h3 style={{ marginTop: 0 }}>Import transactions from CSV</h3>
      <p className="muted" style={{ fontSize: 12 }}>
        Columns (with header row): type,amount,category,description,relatedItemSku,currency
        &nbsp;(type is INCOME or EXPENSE; relatedItemSku and currency may be blank). Amounts at or
        above the approval threshold import as PENDING_APPROVAL.
      </p>
      {error && <div className="error-banner">{error}</div>}
      <div className="import-row">
        <input type="file" accept=".csv" onChange={(e) => setFile(e.target.files?.[0] || null)} />
        <button className="primary" onClick={handleImport} disabled={!file || submitting}>
          {submitting ? "Importing..." : "Import"}
        </button>
      </div>
      {result && (
        <div className="import-result">
          Imported {result.successCount} of {result.totalRows} rows.
          {result.errors.length > 0 && (
            <ul>
              {result.errors.map((e, i) => <li key={i}>{e}</li>)}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}

function NewTransactionForm({ items, onCreated }) {
  const [type, setType] = useState("INCOME");
  const [amount, setAmount] = useState("");
  const [currency, setCurrency] = useState("EUR");
  const [category, setCategory] = useState("");
  const [description, setDescription] = useState("");
  const [relatedItemId, setRelatedItemId] = useState("");
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await createTransaction({
        type,
        amount: Number(amount),
        currency,
        category,
        description: description || undefined,
        relatedItemId: relatedItemId ? Number(relatedItemId) : undefined,
      });
      onCreated();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to record transaction.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="card" style={{ marginBottom: 20, maxWidth: 520 }}>
      {error && <div className="error-banner">{error}</div>}
      <form onSubmit={handleSubmit}>
        <div className="field">
          <label htmlFor="type">Type</label>
          <select id="type" value={type} onChange={(e) => setType(e.target.value)}>
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
          </select>
        </div>
        <div className="form-row">
          <div className="field" style={{ flex: 1 }}>
            <label htmlFor="amount">Amount</label>
            <input id="amount" type="number" min="0" step="0.01" required value={amount} onChange={(e) => setAmount(e.target.value)} />
          </div>
          <div className="field" style={{ flex: 1 }}>
            <label htmlFor="currency">Currency</label>
            <select id="currency" value={currency} onChange={(e) => setCurrency(e.target.value)}>
              {CURRENCIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
        </div>
        <div className="field">
          <label htmlFor="category">Category</label>
          <input id="category" required placeholder="e.g. Sales, Rent, Supplies" value={category} onChange={(e) => setCategory(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="description">Description</label>
          <input id="description" value={description} onChange={(e) => setDescription(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="relatedItem">Related inventory item (optional)</label>
          <select id="relatedItem" value={relatedItemId} onChange={(e) => setRelatedItemId(e.target.value)}>
            <option value="">-- none --</option>
            {items.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select>
        </div>
        <button type="submit" className="primary" disabled={submitting}>
          {submitting ? "Recording..." : "Record transaction"}
        </button>
      </form>
    </div>
  );
}
