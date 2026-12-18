import { useCallback, useEffect, useState } from "react";
import { api, getToken, setToken } from "./api";
import AuthScreen from "./components/AuthScreen";
import Sidebar from "./components/Sidebar";
import GroupView from "./components/GroupView";
import BalancePanel from "./components/BalancePanel";

/**
 * App = poore frontend ka boss component.
 * Yahan data (state) rehta hai, aur bachche components sirf dikhate hain.
 * Isko "lifting state up" kehte hain: ek hi jagah data, sabko props se mile.
 */
export default function App() {
  const [me, setMe] = useState(null);             // logged in user
  const [checking, setChecking] = useState(true); // page load par token check chal raha hai

  const [users, setUsers] = useState([]);
  const [groups, setGroups] = useState([]);
  const [selectedGroupId, setSelectedGroupId] = useState(null);
  const [expenses, setExpenses] = useState([]);
  const [balance, setBalance] = useState(null);
  const [payments, setPayments] = useState([]);

  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const selectedGroup = groups.find((g) => g.id === selectedGroupId) || null;

  // Page khulte hi: agar localStorage me token hai to "main kaun hoon" puchho
  useEffect(() => {
    async function checkLogin() {
      if (!getToken()) {
        setChecking(false);
        return;
      }
      try {
        setMe(await api.me());
      } catch (err) {
        setToken(null); // token purana ya galat hai
      }
      setChecking(false);
    }
    checkLogin();
  }, []);

  // Saara data ek saath laane wala function. Har change ke baad isko call karte hain.
  const refresh = useCallback(async () => {
    if (!me) return;

    try {
      const [userList, groupList] = await Promise.all([api.getUsers(), api.getGroups()]);
      setUsers(userList);
      setGroups(groupList);

      // pehle wala group na mile to pehla group select karo
      let id = selectedGroupId;
      if (!groupList.some((g) => g.id === id)) {
        id = groupList.length > 0 ? groupList[0].id : null;
      }
      setSelectedGroupId(id);

      if (id) {
        const [expenseList, balanceData, paymentList] = await Promise.all([
          api.getExpenses(id),
          api.getBalances(id),
          api.getPayments(id),
        ]);
        setExpenses(expenseList);
        setBalance(balanceData);
        setPayments(paymentList);
      } else {
        setExpenses([]);
        setBalance(null);
        setPayments([]);
      }
      setError("");
    } catch (err) {
      setError(err.message);
    }
  }, [me, selectedGroupId]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  // Chhota helper: har action ke try/catch boilerplate se bachne ke liye
  async function run(action, successMessage) {
    try {
      await action();
      setError("");
      if (successMessage) setNotice(successMessage);
      await refresh();
    } catch (err) {
      setError(err.message);
    }
  }

  function handleLoggedIn(user) {
    setMe(user);
    setNotice("");
  }

  function handleLogout() {
    setToken(null);
    setMe(null);
    setGroups([]);
    setExpenses([]);
    setBalance(null);
  }

  if (checking) {
    return <div className="loading">Loading...</div>;
  }

  if (!me) {
    return <AuthScreen onLoggedIn={handleLoggedIn} />;
  }

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark">₹</span>
          <div>
            <h1>Expense Split</h1>
            <p className="muted small">Spring Boot + React</p>
          </div>
        </div>

        <div className="topbar-right">
          <span className="avatar">{me.name.charAt(0).toUpperCase()}</span>
          <div>
            <div className="strong">{me.name}</div>
            <div className="muted small">{me.email}</div>
          </div>
          <button className="ghost" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      {(error || notice) && (
        <div className="banners">
          {error && <div className="banner error">{error}</div>}
          {notice && (
            <div className="banner success" onClick={() => setNotice("")}>
              {notice}
            </div>
          )}
        </div>
      )}

      <main className="layout">
        <Sidebar
          me={me}
          groups={groups}
          users={users}
          selectedGroup={selectedGroup}
          selectedGroupId={selectedGroupId}
          onSelectGroup={setSelectedGroupId}
          onCreateGroup={(name) => run(() => api.createGroup(name), "Group ban gaya")}
          onAddMember={(userId) => run(() => api.addMember(selectedGroupId, userId))}
        />

        {selectedGroup ? (
          <>
            <GroupView
              group={selectedGroup}
              expenses={expenses}
              onAddExpense={(expense) =>
                run(() => api.addExpense(selectedGroup.id, expense), "Expense add ho gaya")
              }
              onDeleteExpense={(id) => run(() => api.deleteExpense(id), "Expense delete ho gaya")}
            />
            <BalancePanel
              groupId={selectedGroup.id}
              me={me}
              balance={balance}
              payments={payments}
              onPaid={(message) => {
                setNotice(message);
                refresh();
              }}
              onError={setError}
            />
          </>
        ) : (
          <section className="card empty-state">
            <h2>Koi group nahi hai</h2>
            <p className="muted">Left side se naya group banao, phir members add karke kharch daalo.</p>
          </section>
        )}
      </main>
    </div>
  );
}
