// This file is the single place that talks to the backend.
// Better than a fetch in every component: the URL and token handling stay in one place.

const TOKEN_KEY = "expense_split_token";

// The token lives in localStorage so a page refresh keeps you logged in
export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request(path, options = {}) {
  const token = getToken();

  const response = await fetch("/api" + path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      // The JWT goes here. Spring Security reads it and identifies the user.
      ...(token ? { Authorization: "Bearer " + token } : {}),
      ...(options.headers || {}),
    },
  });

  // Token expired / invalid -> log out
  if (response.status === 401) {
    setToken(null);
    throw new Error("Your session expired, please log in again");
  }

  if (!response.ok) {
    // The backend always sends { message: "..." } (GlobalExceptionHandler)
    let message = "Something went wrong";
    try {
      const body = await response.json();
      if (body.message) message = body.message;
    } catch (e) {
      // the body was not JSON, keep the default message
    }
    throw new Error(message);
  }

  // 204 (delete) has no body
  if (response.status === 204) return null;
  return response.json();
}

export const api = {
  // Auth
  login: (email, password) =>
    request("/auth/login", { method: "POST", body: JSON.stringify({ email, password }) }),
  register: (name, email, password) =>
    request("/auth/register", { method: "POST", body: JSON.stringify({ name, email, password }) }),
  me: () => request("/auth/me"),

  // Users
  getUsers: () => request("/users"),

  // Groups
  getGroups: () => request("/groups"),
  createGroup: (name) => request("/groups", { method: "POST", body: JSON.stringify({ name }) }),
  addMember: (groupId, userId) =>
    request(`/groups/${groupId}/members`, { method: "POST", body: JSON.stringify({ userId }) }),

  // Expenses
  getExpenses: (groupId) => request(`/groups/${groupId}/expenses`),
  addExpense: (groupId, expense) =>
    request(`/groups/${groupId}/expenses`, { method: "POST", body: JSON.stringify(expense) }),
  deleteExpense: (expenseId) => request(`/expenses/${expenseId}`, { method: "DELETE" }),

  // Balances
  getBalances: (groupId) => request(`/groups/${groupId}/balances`),

  // Payments (Razorpay test mode / mock mode)
  createPaymentOrder: (groupId, toUserId, amount) =>
    request(`/groups/${groupId}/payments/order`, {
      method: "POST",
      body: JSON.stringify({ toUserId, amount }),
    }),
  verifyPayment: (groupId, data) =>
    request(`/groups/${groupId}/payments/verify`, { method: "POST", body: JSON.stringify(data) }),
  mockPay: (groupId, paymentId) =>
    request(`/groups/${groupId}/payments/${paymentId}/mock-pay`, { method: "POST" }),
  getPayments: (groupId) => request(`/groups/${groupId}/payments`),
};
