// Ye file backend se baat karne ka ek hi jagah hai.
// Har component me fetch likhne se better hai - URL aur token handling ek jagah rahe.

const TOKEN_KEY = "expense_split_token";

// Token browser ke localStorage me rakhte hain, taaki page refresh par login bana rahe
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
      // JWT yahan bhejte hain. Spring Security isko padhkar user pehchanta hai.
      ...(token ? { Authorization: "Bearer " + token } : {}),
      ...(options.headers || {}),
    },
  });

  // Token expire ho gaya / galat hai -> logout
  if (response.status === 401) {
    setToken(null);
    throw new Error("Session khatam ho gaya, dobara login karo");
  }

  if (!response.ok) {
    // Backend hamesha { message: "..." } bhejta hai (GlobalExceptionHandler)
    let message = "Kuch galat ho gaya";
    try {
      const body = await response.json();
      if (body.message) message = body.message;
    } catch (e) {
      // body JSON nahi thi, default message hi rakho
    }
    throw new Error(message);
  }

  // 204 (delete) me koi body nahi hoti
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
