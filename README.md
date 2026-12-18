# Expense Split — Spring Boot + React

An app to track shared spending (flat rent and groceries, a trip, office lunch):
who paid how much, who still owes what, and a short settle-up list that says who pays whom.
Settling up goes through Razorpay (test mode), and the whole app is protected by login and JWT.

> This is an **AI-assisted learning project**. The code was written with AI's help and I am
> going through it line by line and running it myself. That is why almost every line has a comment.

![Dashboard](docs/dashboard.png)

After a payment (the balance clears):

![Payment](docs/payment.png)

---

## 1. What it does

- **Login / Register** — BCrypt password hashing plus a JWT token
- **Groups** — create a group, add members (only members can see that group's data)
- **Expenses** — someone paid, the cost is split between the people you pick (equal split)
- **Balances** — how much each person is plus or minus
- **Settle up** — a short list like "Priya pays Rahul ₹906.66" (as few transfers as possible)
- **Payment** — Razorpay test mode; the balance clears only after the signature is verified
- **H2 database** — nothing to install, and the data is gone when the app stops

---

## 2. Tech stack (and why)

| Layer | Used | Why |
|---|---|---|
| Backend | Spring Boot 2.7 (Java 11) | Runs on Java 11 too, so older laptops are fine |
| Database | H2 (in-memory) | No install needed; switching to MySQL is a 4 line change |
| ORM | Spring Data JPA (Hibernate) | No SQL to write, the method name builds the query |
| Security | Spring Security + JJWT | BCrypt hashing plus stateless JWT auth |
| Frontend | React 18 + Vite | Component based UI, fast dev server |
| Payment | Razorpay Orders API (test mode) | A REST call plus HMAC signature check, no extra SDK |

Libraries are deliberately few: **no Lombok** (so getters and setters stay visible) and
**no Razorpay SDK** (the HTTP call and the signature check are written out, so the flow is readable).

---

## 3. How to run it locally

Requirements: **JDK 11+**, **Maven**, **Node 18+**

### One command path (recommended)

```bash
# 1. build the frontend first (the output goes into Spring Boot's static folder)
cd frontend
npm install
npm run build
cd ..

# 2. run the backend (it serves the API and the frontend on 8080)
mvn spring-boot:run
```

Open **http://localhost:8080**

### Development path (with hot reload)

```bash
# Terminal 1 — backend
mvn spring-boot:run

# Terminal 2 — frontend (the Vite proxy forwards /api to port 8080)
cd frontend
npm run dev        # http://localhost:5173
```

### Demo logins

| Email | Password |
|---|---|
| shashi@example.com | password123 |
| rahul@example.com | password123 |
| priya@example.com | password123 |

You can also create a new account from the "Create account" tab.

### Looking at the database

`http://localhost:8080/h2-console` → JDBC URL `jdbc:h2:mem:expensesplit`, user `sa`, empty password.

---

## 4. Folder structure

```
expense-split-springboot/
├── src/main/java/com/shashi/expensesplit/
│   ├── ExpenseSplitApplication.java     # main() — the app starts here
│   ├── model/                           # database tables (Entity)
│   │   ├── User.java                    # user + BCrypt passwordHash
│   │   ├── Group.java                   # group + members (ManyToMany)
│   │   ├── Expense.java                 # one expense
│   │   ├── ExpenseShare.java            # one share of an expense (who owes what)
│   │   └── Payment.java                 # settle-up payment (CREATED / PAID)
│   ├── repository/                      # database access (JpaRepository)
│   ├── service/                         # business logic
│   │   ├── ExpenseService.java          # add an expense + equal split
│   │   ├── BalanceService.java          # balances + settle-up algorithm
│   │   ├── PaymentService.java          # Razorpay order + signature verify
│   │   └── ApiException.java            # our own exception
│   ├── security/
│   │   ├── JwtService.java              # create / read a token
│   │   ├── JwtAuthFilter.java           # checks the token on every request
│   │   ├── SecurityUtils.java           # "who is logged in right now"
│   │   └── GroupGuard.java              # "is this user a member of this group"
│   ├── controller/                      # HTTP endpoints
│   ├── dto/                             # request/response classes
│   └── config/                          # SecurityConfig, WebConfig (CORS), DemoDataSeeder
├── src/main/resources/
│   ├── application.properties            # config (DB, JWT secret, Razorpay keys)
│   └── static/                           # built React files (produced by npm run build)
└── frontend/
    └── src/
        ├── App.jsx                       # the whole layout + state
        ├── api.js                        # all backend calls in one place
        ├── format.js                     # ₹ formatting
        └── components/
            ├── AuthScreen.jsx            # login / register
            ├── Sidebar.jsx               # groups + members
            ├── GroupView.jsx             # expenses + new expense form
            └── BalancePanel.jsx          # balances + settle up + payment
```

### The journey of one request (adding an expense)

```
React (GroupView.jsx)
  → api.addExpense()            POST /api/groups/1/expenses  (Bearer token)
    → JwtAuthFilter             checks the token → sets the user
      → SecurityConfig          /api/** requires a login
        → GroupController       is this user a member? (GroupGuard)
          → ExpenseService      validate → split the amount equally → save
            → ExpenseRepository  insert into H2
  ← ExpenseDto (JSON)           React updates state → UI refreshes
```

---

## 5. Database tables

| Table | What it holds |
|---|---|
| `app_user` | id, name, email (unique), password_hash |
| `expense_group` | id, name |
| `group_member` | group_id + user_id (the join table for ManyToMany) |
| `expense` | id, group_id, paid_by, description, amount, spent_on |
| `expense_share` | expense_id, user_id, amount (each person's share) |
| `payment` | id, group_id, from_user, to_user, amount, status, razorpay_order_id, razorpay_payment_id |

---

## 6. API endpoints

`🔓` = no login needed, `🔒` = needs a JWT

| Method | URL | What it does |
|---|---|---|
| 🔓 POST | `/api/auth/register` | new account + token |
| 🔓 POST | `/api/auth/login` | email/password → token |
| 🔒 GET | `/api/auth/me` | who is logged in right now |
| 🔒 GET | `/api/users` | all users (needed to add a member) |
| 🔒 GET | `/api/groups` | only my groups |
| 🔒 POST | `/api/groups` | new group (you become a member yourself) |
| 🔒 POST | `/api/groups/{id}/members` | add a member (body: `{"userId": 2}`) |
| 🔒 GET | `/api/groups/{id}/expenses` | the group's expenses |
| 🔒 POST | `/api/groups/{id}/expenses` | new expense + split |
| 🔒 DELETE | `/api/expenses/{id}` | delete an expense |
| 🔒 GET | `/api/groups/{id}/balances` | balances + settle-up list |
| 🔒 POST | `/api/groups/{id}/payments/order` | create a payment order |
| 🔒 POST | `/api/groups/{id}/payments/verify` | verify the Razorpay signature |
| 🔒 POST | `/api/groups/{id}/payments/{pid}/mock-pay` | simulate a payment in mock mode |
| 🔒 GET | `/api/groups/{id}/payments` | payment history |

Body for a new expense:

```json
{
  "description": "Pizza night",
  "amount": 1250,
  "paidByUserId": 1,
  "participantIds": [1, 2, 3],
  "spentOn": "2026-12-18"
}
```

---

## 7. How the security works

1. **Password** — hashed with `BCryptPasswordEncoder`. The plain password is never stored.
   BCrypt adds a fresh salt every time, so the same password produces a different hash each run.
2. **Login** — when the email and password match, the API returns a **JWT**
   (`Authorization: Bearer <token>`).
3. **Every request** — `JwtAuthFilter` checks the token's signature and puts the user into the
   `SecurityContext`. There is no session (stateless): the server does not remember who logged in.
4. **Authorization** — `GroupGuard` checks that you are a member of that group.
   Not a member → **403 Forbidden**. Missing or bad token → **401 Unauthorized**.
5. **Payment** — the Razorpay signature `HMAC_SHA256(order_id + "|" + payment_id, key_secret)`
   is recomputed with our secret and compared. No match, no PAID payment.

---

## 8. Payment flow (Razorpay test mode)

```
1. The user clicks "Pay"
2. POST /payments/order      → the backend creates an order on Razorpay (amount in paise)
3. Frontend                  → the Razorpay checkout popup opens (pay with a test card)
4. POST /payments/verify     → the backend verifies the signature → payment PAID
5. Balances are recalculated → the debt goes down
```

**How to add test keys:**

1. Create an account at https://dashboard.razorpay.com and switch **Test Mode** on
2. Settings → API Keys → **Generate Test Key**
3. Put them into `src/main/resources/application.properties`:

```properties
razorpay.key.id=rzp_test_xxxxxxxx
razorpay.key.secret=xxxxxxxxxxxxxxxx
```

Test card: `4111 1111 1111 1111`, any future expiry, any CVV. **Test mode never moves real money.**

**No keys?** The app runs in **mock mode**: it creates a fake order and the "Pay" click
simulates the payment (`/mock-pay`). The flow stays the same, only no money moves, so the app
works without an account. As soon as real keys are added it uses the real Razorpay checkout.

> Never commit test keys either. In production pass them as environment variables.

---

## 9. The balance and settle-up maths

Each user's **net**:

```
net = (what they paid) − (their share) + (settle-up payments they sent) − (what they received)
```

- `net > 0` → they are owed money (creditor, green)
- `net < 0` → they owe money (debtor, red)
- the sum across everyone is always **0**

**Settle-up (greedy):** match the biggest debtor with the biggest creditor, transfer the smaller
amount, reduce both balances, repeat. The number of transfers stays at `n-1` or less.

**Rounding:** splitting ₹1000 between 3 people gives `333.333...`
We give everyone `333.33` and the leftover `0.01` goes to the first participant, so the total is
exactly ₹1000.00. That is also why the code uses `BigDecimal` and not `double`
(`0.1 + 0.2 = 0.30000000000000004`).

---

## 10. Interview questions this project prepares you for (with answers)

**1. What is a JWT and how is it different from session based login?**
A JWT is a signed token whose payload holds the email and an expiry. The server signs it with a secret.
With sessions the server has to remember who is logged in (in memory or a database); with a JWT it does not,
because every request carries the token and the server only checks the signature. That makes it stateless and
friendly to multiple servers. Trade-off: you cannot revoke a token instantly, which is why the expiry is short.

**2. Why BCrypt for passwords and not SHA-256?**
SHA-256 is very fast, so an attacker with a GPU can try billions of hashes per second.
BCrypt is deliberately slow (cost factor 10 is roughly 100ms per hash) and adds a random salt to every hash,
so rainbow tables do not work and brute force becomes expensive.

**3. What is the difference between `@RestController` and `@Controller`?**
`@Controller` returns a view (HTML/JSP). `@RestController` is `@Controller` + `@ResponseBody`,
so the return value becomes the JSON response body, which is what a REST API needs.

**4. What does `@Transactional` do?**
All database changes inside the method run in one transaction: if everything succeeds it commits,
if an exception is thrown everything rolls back. In `ExpenseService.addExpense()` the expense and all of its
shares are saved together, so you never end up with half an expense.

**5. Why keep money in `BigDecimal` and not `double`?**
`double` is binary floating point, so `0.1 + 0.2` gives `0.30000000000000004`. Money must be exact,
so the code uses `BigDecimal` (precision 12, scale 2) and handles rounding explicitly with `RoundingMode.DOWN`.

**6. Why not send entities as JSON? Why DTOs?**
Entities carry Hibernate's lazy collections, which cause `LazyInitializationException` or infinite recursion
(User → Group → User → ...) while serialising. A DTO also decides what leaves the API (the password hash never does)
and keeps the API contract stable when the entity changes.

**7. Lazy vs eager loading?**
Lazy loads data when it is used; eager loads it together with the parent. `Group.members` is eager because the UI
always needs the members. Lazy loading causes the "N+1 query" problem (101 queries for 100 groups), while eager
loading can fetch too much, so it is a deliberate choice.

**8. How do you compute the balances, and what is the settle-up algorithm?**
Each user's net = paid − their share ± payments. Then a greedy pass: biggest debtor with biggest creditor,
transfer the smaller amount, repeat. Sorting makes it `O(n log n)`, and it needs at most `n-1` transfers.

**9. Why is Razorpay signature verification necessary?**
Without it, anyone could call `POST /payments/verify` and claim "I paid". Razorpay sends
`HMAC_SHA256(order_id + "|" + payment_id, key_secret)`; we rebuild the same value with our secret and compare.
The secret lives only on the server, so the signature cannot be forged.

**10. Difference between 401 and 403?**
**401 Unauthorized** = "I do not know who you are" (log in, or the token is bad).
**403 Forbidden** = "I know who you are, but you are not allowed to do this".
In this app: no token → 401, not a member of the group → 403.

**11. What is CORS and why is it needed here?**
The browser blocks a page from calling an API on a different origin unless the server allows it.
In development React runs on `5173` and the API on `8080`, so `WebConfig` allows `5173`.
In production both are served from the same origin (8080), so it is not needed.

**12. What would you change for production?**
Replace H2 with MySQL or Postgres (`ddl-auto=validate` plus Flyway migrations), move the JWT secret to an
environment variable, use live Razorpay keys plus a webhook, add rate limiting and a password reset flow,
and limit `/api/users` to people you already share a group with.

---

## 11. What could be added next

- Unequal splits (percentage or exact amounts)
- Editing an expense (today you can only delete)
- Receipt image upload
- Group invite links by email
- A Razorpay **webhook**, so the payment is confirmed server side even if the checkout tab closes
- Deployment: backend on Render or Railway, frontend on Vercel

---

## 12. How this project was verified

- `mvn package` builds successfully
- API tests: register/login (200), no token (401), a non-member on someone else's group (403),
  adding an expense with an equal split, the 1000/3 rounding case, payment order → mock pay → balance cleared
- Frontend build (`npm run build`) plus a real browser session: login, add an expense, and the payment flow
