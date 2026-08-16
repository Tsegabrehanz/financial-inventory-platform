import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  createInventoryItem, deleteInventoryItem, downloadInventoryReport, getCurrentUser,
  importInventoryCsv, listInventory, reactivateInventoryItem, updateInventoryItem, ApiError,
} from "../api";
import { useRealtimeUpdates } from "../hooks/useRealtimeUpdates";
import { money, CURRENCIES } from "../currency";

export default function Inventory() {
  const [items, setItems] = useState(null);
  const [error, setError] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [editingItem, setEditingItem] = useState(null);
  const [showInactive, setShowInactive] = useState(false);
  const user = getCurrentUser();
  const canManage = user?.role === "ADMIN" || user?.role === "SUPER_ADMIN";

  function reload() {
    listInventory(showInactive)
      .then(setItems)
      .catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load inventory."));
  }

  useEffect(reload, [showInactive]);
  useRealtimeUpdates(() => reload());

  async function handleDelete(item) {
    if (!window.confirm(`Delete "${item.name}"? This deactivates it - its history is kept, and it can be restored later.`)) {
      return;
    }
    try {
      await deleteInventoryItem(item.id);
      reload();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to delete item.");
    }
  }

  async function handleReactivate(item) {
    try {
      await reactivateInventoryItem(item.id);
      reload();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to reactivate item.");
    }
  }

  return (
    <>
      <h1 className="page-title">Inventory</h1>
      {error && <div className="error-banner">{error}</div>}

      <div style={{ marginBottom: 16, display: "flex", gap: 10, alignItems: "center", flexWrap: "wrap" }}>
        {canManage && (
          <button className="primary" onClick={() => { setEditingItem(null); setShowForm((v) => !v); }}>
            {showForm ? "Cancel" : "+ New Item"}
          </button>
        )}
        <button className="primary" onClick={downloadInventoryReport}>Download CSV Report</button>
        <label style={{ fontSize: 13, display: "flex", alignItems: "center", gap: 6 }}>
          <input type="checkbox" checked={showInactive} onChange={(e) => setShowInactive(e.target.checked)} />
          Show deleted items
        </label>
      </div>

      {canManage && <CsvImportBox onImported={reload} />}

      {(showForm || editingItem) && (
        <ItemForm
          existing={editingItem}
          onSaved={() => { setShowForm(false); setEditingItem(null); reload(); }}
          onCancel={() => { setShowForm(false); setEditingItem(null); }}
        />
      )}

      <div className="card">
        {items === null && !error && <p className="muted">Loading...</p>}
        {items && items.length === 0 && <p className="muted">No items yet.</p>}
        {items && items.length > 0 && (
          <table className="data">
            <thead>
              <tr>
                <th>SKU</th><th>Name</th><th>Category</th><th>On hand</th>
                <th>Threshold</th><th>Unit price</th><th>Status</th>
                {canManage && <th></th>}
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id} style={{ opacity: item.active ? 1 : 0.55 }}>
                  <td>{item.sku}</td>
                  <td><Link to={`/inventory/${item.id}`}>{item.name}</Link></td>
                  <td>{item.category || <span className="muted">-</span>}</td>
                  <td>
                    {item.lowStock ? <span className="badge low-stock">{item.quantityOnHand}</span> : item.quantityOnHand}
                  </td>
                  <td>{item.reorderThreshold}</td>
                  <td>{money(item.unitPrice, item.currency)}</td>
                  <td>{item.active ? "Active" : <span className="muted">Deleted</span>}</td>
                  {canManage && (
                    <td>
                      {item.active ? (
                        <div style={{ display: "flex", gap: 6 }}>
                          <button className="primary" onClick={() => { setShowForm(false); setEditingItem(item); }}>Edit</button>
                          <button className="secondary" onClick={() => handleDelete(item)}>Delete</button>
                        </div>
                      ) : (
                        <button className="primary" onClick={() => handleReactivate(item)}>Restore</button>
                      )}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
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
      const res = await importInventoryCsv(file);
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
      <h3 style={{ marginTop: 0 }}>Import inventory from CSV</h3>
      <p className="muted" style={{ fontSize: 12 }}>
        Columns (with header row): sku,name,category,quantityOnHand,reorderThreshold,unitPrice,currency
        &nbsp;(currency column is optional)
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

function ItemForm({ existing, onSaved, onCancel }) {
  const isEdit = !!existing;
  const [sku, setSku] = useState(existing?.sku || "");
  const [name, setName] = useState(existing?.name || "");
  const [category, setCategory] = useState(existing?.category || "");
  const [quantityOnHand, setQuantityOnHand] = useState(existing?.quantityOnHand ?? 0);
  const [reorderThreshold, setReorderThreshold] = useState(existing?.reorderThreshold ?? 5);
  const [unitPrice, setUnitPrice] = useState(existing?.unitPrice ?? "");
  const [currency, setCurrency] = useState(existing?.currency || "EUR");
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      if (isEdit) {
        await updateInventoryItem(existing.id, {
          name, category,
          reorderThreshold: Number(reorderThreshold),
          unitPrice: Number(unitPrice),
          currency,
        });
      } else {
        await createInventoryItem({
          sku, name, category,
          quantityOnHand: Number(quantityOnHand),
          reorderThreshold: Number(reorderThreshold),
          unitPrice: Number(unitPrice),
          currency,
        });
      }
      onSaved();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : `Failed to ${isEdit ? "update" : "create"} item.`);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="card" style={{ marginBottom: 20, maxWidth: 520 }}>
      <h3 style={{ marginTop: 0 }}>{isEdit ? `Edit ${existing.name}` : "New Item"}</h3>
      {error && <div className="error-banner">{error}</div>}
      <form onSubmit={handleSubmit}>
        <div className="field">
          <label htmlFor="sku">SKU</label>
          <input id="sku" required disabled={isEdit} value={sku} onChange={(e) => setSku(e.target.value)} />
          {isEdit && <p className="muted" style={{ fontSize: 11, marginTop: 4 }}>SKU cannot be changed after creation.</p>}
        </div>
        <div className="field">
          <label htmlFor="name">Name</label>
          <input id="name" required value={name} onChange={(e) => setName(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="category">Category</label>
          <input id="category" value={category} onChange={(e) => setCategory(e.target.value)} />
        </div>
        <div className="form-row">
          {!isEdit && (
            <div className="field" style={{ flex: 1 }}>
              <label htmlFor="qty">Initial quantity</label>
              <input id="qty" type="number" min="0" value={quantityOnHand} onChange={(e) => setQuantityOnHand(e.target.value)} />
            </div>
          )}
          <div className="field" style={{ flex: 1 }}>
            <label htmlFor="threshold">Reorder threshold</label>
            <input id="threshold" type="number" min="0" value={reorderThreshold} onChange={(e) => setReorderThreshold(e.target.value)} />
          </div>
          <div className="field" style={{ flex: 1 }}>
            <label htmlFor="price">Unit price</label>
            <input id="price" type="number" min="0" step="0.01" required value={unitPrice} onChange={(e) => setUnitPrice(e.target.value)} />
          </div>
          <div className="field" style={{ flex: 1 }}>
            <label htmlFor="currency">Currency</label>
            <select id="currency" value={currency} onChange={(e) => setCurrency(e.target.value)}>
              {CURRENCIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
        </div>
        <div style={{ display: "flex", gap: 10 }}>
          <button type="submit" className="primary" disabled={submitting}>
            {submitting ? "Saving..." : isEdit ? "Save changes" : "Create item"}
          </button>
          {isEdit && <button type="button" className="secondary" onClick={onCancel}>Cancel</button>}
        </div>
      </form>
    </div>
  );
}
