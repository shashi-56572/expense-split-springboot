// Paisa Indian style me dikhane ke liye: 1234.5 -> ₹1,234.50
const inr = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
  minimumFractionDigits: 2,
});

export function money(value) {
  return inr.format(Number(value || 0));
}

// Date ko chhota sa dikhane ke liye: 2026-12-18 -> 18 Dec
export function shortDate(isoDate) {
  if (!isoDate) return "";
  const d = new Date(isoDate);
  return d.toLocaleDateString("en-IN", { day: "numeric", month: "short" });
}
