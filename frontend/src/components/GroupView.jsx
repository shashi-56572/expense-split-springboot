import { useState } from "react";
import { money, shortDate } from "../format";

/**
 * GroupView: ek group ke expenses + naya expense add karne ka form.
 * Split hamesha barabar (equal) hota hai, isliye user sirf participants chunta hai.
 */
export default function GroupView({ group, expenses, onAddExpense, onDeleteExpense }) {
  const [description, setDescription] = useState("");
  const [amount, setAmount] = useState("");
  const [paidByUserId, setPaidByUserId] = useState("");
  const [participantIds, setParticipantIds] = useState([]);

  const total = expenses.reduce((sum, expense) => sum + Number(expense.amount), 0);

  function toggleParticipant(id) {
    setParticipantIds((current) =>
      current.includes(id) ? current.filter((x) => x !== id) : [...current, id]
    );
  }

  async function submit(event) {
    event.preventDefault();

    // Koi checkbox nahi chuna to sab members ko barabar baant do
    const participants =
      participantIds.length > 0 ? participantIds : group.members.map((m) => m.id);

    await onAddExpense({
      description: description.trim(),
      amount: Number(amount),
      paidByUserId: Number(paidByUserId || group.members[0].id),
      participantIds: participants,
    });

    setDescription("");
    setAmount("");
    setParticipantIds([]);
  }

  return (
    <section className="card grow">
      <div className="card-head">
        <div>
          <h2>{group.name}</h2>
          <p className="muted small">
            {group.members.length} members · {expenses.length} expenses
          </p>
        </div>
        <div className="total">
          <span className="muted small">Total kharch</span>
          <strong>{money(total)}</strong>
        </div>
      </div>

      <ul className="expense-list">
        {expenses.map((expense) => (
          <li key={expense.id} className="expense">
            <div className="expense-main">
              <div className="expense-title">
                <strong>{expense.description}</strong>
                <span className="muted small">{shortDate(expense.spentOn)}</span>
              </div>
              <p className="muted small">
                {expense.paidByName} ne paya · {expense.shares.length} logon me split
              </p>
              <div className="chips">
                {expense.shares.map((share) => (
                  <span className="chip" key={share.userId}>
                    {share.userName} {money(share.amount)}
                  </span>
                ))}
              </div>
            </div>

            <div className="expense-right">
              <strong>{money(expense.amount)}</strong>
              <button className="link" onClick={() => onDeleteExpense(expense.id)}>
                delete
              </button>
            </div>
          </li>
        ))}

        {expenses.length === 0 && (
          <li className="muted">Abhi koi kharch nahi. Neeche se add karo.</li>
        )}
      </ul>

      <form className="expense-form" onSubmit={submit}>
        <h3 className="section-title">Naya kharch</h3>

        <div className="row">
          <input
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Kya tha? (jaise Pizza)"
            required
          />
          <input
            type="number"
            min="1"
            step="0.01"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            placeholder="Amount ₹"
            required
          />
        </div>

        <div className="row">
          <label className="field">
            Kisne paya
            <select value={paidByUserId} onChange={(e) => setPaidByUserId(e.target.value)}>
              {group.members.map((member) => (
                <option key={member.id} value={member.id}>
                  {member.name}
                </option>
              ))}
            </select>
          </label>

          <div className="field">
            Kiske beech split
            <div className="checkbox-row">
              {group.members.map((member) => (
                <label className="checkbox" key={member.id}>
                  <input
                    type="checkbox"
                    checked={participantIds.length === 0 || participantIds.includes(member.id)}
                    onChange={() => toggleParticipant(member.id)}
                  />
                  {member.name}
                </label>
              ))}
            </div>
          </div>
        </div>

        <button className="primary" type="submit">
          Expense add karo
        </button>
      </form>
    </section>
  );
}
