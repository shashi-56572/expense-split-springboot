import { useState } from "react";
import { api } from "../api";
import { money } from "../format";

/**
 * BalancePanel: who is plus/minus, and the "settle up" list.
 *
 * The Pay button works in two ways:
 *  1. Razorpay test keys are configured -> the Razorpay checkout popup opens
 *  2. No keys (mock mode) -> the backend "simulates" it, no money moves
 *
 * The flow is the same in both: create an order -> confirm the payment -> refresh balances.
 */
export default function BalancePanel({ groupId, me, balance, payments, onPaid, onError }) {
  const [paying, setPaying] = useState(null);

  // Load the Razorpay checkout.js script only when it is needed
  function loadRazorpayScript() {
    return new Promise((resolve, reject) => {
      if (window.Razorpay) return resolve();
      const script = document.createElement("script");
      script.src = "https://checkout.razorpay.com/v1/checkout.js";
      script.onload = () => resolve();
      script.onerror = () => reject(new Error("Razorpay checkout load nahi hua"));
      document.body.appendChild(script);
    });
  }

  async function pay(settlement) {
    setPaying(settlement.toUserId);
    try {
      // Step 1: get an order from the backend
      const order = await api.createPaymentOrder(groupId, settlement.toUserId, settlement.amount);

      if (order.mock) {
        // Mock mode: just say "payment done" (development only)
        await api.mockPay(groupId, order.paymentId);
        onPaid(`Test payment ho gaya: ${money(settlement.amount)} ${settlement.toName} ko`);
      } else {
        // The real Razorpay test checkout
        await loadRazorpayScript();
        const razorpay = new window.Razorpay({
          key: order.keyId,
          amount: Math.round(Number(order.amount) * 100), // paise me
          currency: order.currency,
          order_id: order.orderId,
          name: "Expense Split",
          description: `Settle up: ${order.toName}`,
          handler: async (response) => {
            // Step 3: verify the signature, only then does the balance clear
            await api.verifyPayment(groupId, {
              orderId: response.razorpay_order_id,
              paymentId: response.razorpay_payment_id,
              signature: response.razorpay_signature,
            });
            onPaid(`Payment ho gaya: ${money(settlement.amount)} ${settlement.toName} ko`);
          },
          theme: { color: "#4f46e5" },
        });
        razorpay.open();
      }
    } catch (err) {
      onError(err.message);
    } finally {
      setPaying(null);
    }
  }

  if (!balance) return null;

  return (
    <aside className="sidebar">
      <section className="card">
        <h2 className="section-title">Balances</h2>

        <ul className="balance-list">
          {balance.members.map((member) => {
            const value = Number(member.net);
            return (
              <li key={member.userId}>
                <span>{member.name}</span>
                <strong className={value > 0 ? "positive" : value < 0 ? "negative" : "muted"}>
                  {value > 0 ? "+" : ""}
                  {money(value)}
                </strong>
              </li>
            );
          })}
        </ul>
      </section>

      <section className="card">
        <h2 className="section-title">Settle up</h2>

        {balance.settlements.length === 0 ? (
          <p className="muted small">Sab hisaab barabar hai. Kisi ko kuch dena nahi hai.</p>
        ) : (
          <ul className="settle-list">
            {balance.settlements.map((settlement) => (
              <li key={settlement.fromUserId + "-" + settlement.toUserId}>
                <div className="settle-text">
                  <div className="settle-names">
                    <strong>{settlement.fromName}</strong>
                    <span className="muted">→</span>
                    <strong>{settlement.toName}</strong>
                  </div>
                  <div className="muted small">{money(settlement.amount)}</div>
                </div>

                {/* The Pay button only appears on your own debt.
                    You cannot pay someone else's debt. */}
                    Kisi aur ka udhaar aap nahi bhar sakte. */}
                {settlement.fromUserId === me.id ? (
                  <button
                    className="primary small-btn"
                    disabled={paying === settlement.toUserId}
                    onClick={() => pay(settlement)}
                  >
                    {paying === settlement.toUserId ? "..." : "Pay"}
                  </button>
                ) : (
                  <span className="tag">{settlement.fromName} dega</span>
                )}
              </li>
            ))}
          </ul>
        )}

        <p className="hint">
          Razorpay test mode. Keys na hone par payment "simulate" hota hai, asli paisa nahi jata.
        </p>
      </section>

      {payments.length > 0 && (
        <section className="card">
          <h2 className="section-title">Payments</h2>
          <ul className="payment-list">
            {payments.map((payment) => (
              <li key={payment.id}>
                <div>
                  <strong>{payment.fromName}</strong> → <strong>{payment.toName}</strong>
                  <div className="muted small">{payment.razorpayPaymentId || payment.status}</div>
                </div>
                <div className="payment-right">
                  <strong>{money(payment.amount)}</strong>
                  <span className={payment.status === "PAID" ? "tag paid" : "tag"}>{payment.status}</span>
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}
    </aside>
  );
}
