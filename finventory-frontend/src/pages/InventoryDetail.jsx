import { useCallback, useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { getInventoryItem, getItemMovements, recordMovement, ApiError } from "../api";
import { useRealtimeUpdates } from "../hooks/useRealtimeUpdates";
import { money } from "../currency";

const MOVEMENT_TYPES = ["IN", "OUT", "ADJUSTMENT"];

export default function InventoryDetail() {
  const { id } = useParams();
  const [item, setItem] = useState(null);
  const [movements, setMovements] = useState([]);
  const [error, setError] = useState(null);

  const [type, setType] = useState("IN");
  const [quantity, setQuantity] = useState(1);
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState(null);

  const reload = useCallback(() => {
    getInventoryItem(id).then(setItem).catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load item."));
    getItemMovements(id).then(setMovements).catch(() => {});
  }, [id]);

  useEffect(reload, [reload]);
  useRealtimeUpdates(() => reload());

  async function handleSubmit(e) {
    e.preventDefault();
    setFormError(null);
    setBusy(true);
    try {
      await recordMovement(id, { type, quantity: Number(quantity), note: note || undefined });
      setNote("");
      reload();
    } catch (err) {
      setFormError(err instanceof ApiError ? err.message : "Failed to record movement.");
    } finally {
      setBusy(false);
    }
  }

  if (error) return <div className="error-banner">{error}</div>;
  if (!item) return <p className="muted">Loading...</p>;

  return (
    <>
      <h1 className="page-title">{item.name}</h1>

      <div className="card" style={{ marginBottom: 20 }}>
        <p className="muted">SKU: {item.sku} {item.category && <>&middot; {item.category}</>}</p>
        <p>
          On hand: {item.lowStock ? <span className="badge low-stock">{item.quantityOnHand}</span> : item.quantityOnHand}
          {" "}&middot; Reorder threshold: {item.reorderThreshold}
          {" "}&middot; Unit price: {money(item.unitPrice, item.currency)}
        </p>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <h3 style={{ marginTop: 0 }}>Record stock movement</h3>
        {formError && <div className="error-banner">{formError}</div>}
        <form onSubmit={handleSubmit} className="form-row">
          <div className="field" style={{ marginBottom: 0 }}>
            <select value={type} onChange={(e) => setType(e.target.value)}>
              {MOVEMENT_TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="field" style={{ marginBottom: 0 }}>
            <input
              type="number"
              value={quantity}
              onChange={(e) => setQuantity(e.target.value)}
              title={type === "ADJUSTMENT" ? "Signed delta (negative to decrease)" : "Positive quantity"}
            />
          </div>
          <div className="field" style={{ flex: 1, marginBottom: 0 }}>
            <input placeholder="optional note" value={note} onChange={(e) => setNote(e.target.value)} />
          </div>
          <button type="submit" className="primary" disabled={busy}>Record</button>
        </form>
        {type === "ADJUSTMENT" && (
          <p className="muted" style={{ fontSize: 12, marginTop: 8, marginBottom: 0 }}>
            Adjustment quantity is signed: use a negative number to decrease stock.
          </p>
        )}
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Movement history</h3>
        {movements.length === 0 && <p className="muted">No movements recorded yet.</p>}
        {movements.length > 0 && (
          <table className="data">
            <thead>
              <tr><th>When</th><th>Type</th><th>Qty</th><th>Resulting</th><th>By</th><th>Note</th></tr>
            </thead>
            <tbody>
              {movements.map((m) => (
                <tr key={m.id}>
                  <td className="muted">{new Date(m.timestamp).toLocaleString()}</td>
                  <td><span className={`badge type-${m.type}`}>{m.type}</span></td>
                  <td>{m.quantity}</td>
                  <td>{m.resultingQuantity}</td>
                  <td className="muted">{m.performedByUsername}</td>
                  <td>{m.note}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}
