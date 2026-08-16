// api.js
//
// Responsibility: the single place that talks to the backend REST API
// and holds the current JWT. Every page calls functions from here
// instead of building fetch() calls or touching sessionStorage directly.

const API_BASE = import.meta.env.VITE_API_BASE || "http://localhost:8081/api";
const TOKEN_KEY = "finventory_token";
const USER_KEY = "finventory_user";

export function saveSession(token, userId, username, role) {
  sessionStorage.setItem(TOKEN_KEY, token);
  sessionStorage.setItem(USER_KEY, JSON.stringify({ userId, username, role }));
}

export function clearSession() {
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}

export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function getCurrentUser() {
  const raw = sessionStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
}

export function isLoggedIn() {
  return getToken() !== null;
}

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(path, options = {}) {
  const token = getToken();
  const headers = {
    "Content-Type": "application/json",
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (response.status === 401) {
    clearSession();
    throw new ApiError(401, "Session expired. Please log in again.");
  }
  if (response.status === 403) {
    throw new ApiError(403, "You are not authorized to do that.");
  }
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new ApiError(response.status, body.error || `Request failed (${response.status})`);
  }
  if (response.status === 204) {
    return null;
  }
  return response.json();
}

export async function login(username, password) {
  const response = await fetch(`${API_BASE}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (response.status === 401) {
    throw new ApiError(401, "Incorrect username or password.");
  }
  if (!response.ok) {
    throw new ApiError(response.status, "Could not reach the server. Is the backend running?");
  }
  const data = await response.json();
  saveSession(data.token, data.userId, data.username, data.role);
  return data;
}

export function logout() {
  clearSession();
}

export const listInventory = (includeInactive = false) =>
  request(`/inventory${includeInactive ? "?includeInactive=true" : ""}`);
export const getInventoryItem = (id) => request(`/inventory/${id}`);
export const getItemMovements = (id) => request(`/inventory/${id}/movements`);
export const createInventoryItem = (body) =>
  request("/inventory", { method: "POST", body: JSON.stringify(body) });
export const updateInventoryItem = (id, body) =>
  request(`/inventory/${id}`, { method: "PUT", body: JSON.stringify(body) });
export const deleteInventoryItem = (id) =>
  request(`/inventory/${id}`, { method: "DELETE" });
export const reactivateInventoryItem = (id) =>
  request(`/inventory/${id}/reactivate`, { method: "POST" });
export const recordMovement = (itemId, body) =>
  request(`/inventory/${itemId}/movements`, { method: "POST", body: JSON.stringify(body) });

export const listTransactions = () => request("/transactions");
export const listPendingTransactions = () => request("/transactions/pending");
export const createTransaction = (body) =>
  request("/transactions", { method: "POST", body: JSON.stringify(body) });
export const approveTransaction = (id) =>
  request(`/transactions/${id}/approve`, { method: "POST" });
export const rejectTransaction = (id) =>
  request(`/transactions/${id}/reject`, { method: "POST" });
export const voidTransaction = (id, reason) =>
  request(`/transactions/${id}/void`, { method: "POST", body: JSON.stringify({ reason }) });

export const getDashboard = () => request("/analytics/dashboard");

export const listUsers = () => request("/users");
export const createUser = (body) =>
  request("/users", { method: "POST", body: JSON.stringify(body) });
export const setUserStatus = (id, enabled) =>
  request(`/users/${id}/status`, { method: "PUT", body: JSON.stringify({ enabled }) });
export const changeOwnPassword = (currentPassword, newPassword) =>
  request("/users/me/password", { method: "PUT", body: JSON.stringify({ currentPassword, newPassword }) });

// File uploads use FormData - never set Content-Type manually here, the
// browser must set it (including the multipart boundary) itself.
async function uploadCsv(path, file) {
  const token = getToken();
  const formData = new FormData();
  formData.append("file", file);

  const response = await fetch(`${API_BASE}${path}`, {
    method: "POST",
    headers: token ? { Authorization: `Bearer ${token}` } : {},
    body: formData,
  });

  if (response.status === 401) {
    clearSession();
    throw new ApiError(401, "Session expired. Please log in again.");
  }
  if (response.status === 403) {
    throw new ApiError(403, "You are not authorized to do that.");
  }
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new ApiError(response.status, body.error || `Import failed (${response.status})`);
  }
  return response.json();
}

export const importInventoryCsv = (file) => uploadCsv("/import/inventory", file);
export const importTransactionsCsv = (file) => uploadCsv("/import/transactions", file);

// Downloads a report CSV and triggers the browser's normal file-save
// behavior, rather than returning the text - the backend already sets
// Content-Disposition: attachment, so we just need to turn the response
// into a Blob and click a throwaway <a> link.
async function downloadCsv(path, suggestedFilename) {
  const token = getToken();
  const response = await fetch(`${API_BASE}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (response.status === 401) {
    clearSession();
    throw new ApiError(401, "Session expired. Please log in again.");
  }
  if (!response.ok) {
    throw new ApiError(response.status, `Report download failed (${response.status})`);
  }
  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = suggestedFilename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
}

export const downloadInventoryReport = () => downloadCsv("/reports/inventory.csv", "inventory-report.csv");
export const downloadTransactionsReport = () => downloadCsv("/reports/transactions.csv", "transactions-report.csv");

export { API_BASE };
