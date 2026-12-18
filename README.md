# Expense Split — Spring Boot + React

Group kharch (jaise flat ka rashan, trip ka hotel, office lunch) ko track karne wala app:
kaun kitna paya, kis par kitna baaki hai, aur kaun kisko kitna de — sab ek jagah.
Settle-up ka payment Razorpay (test mode) se hota hai, aur poora app login/JWT se protect hai.

> Ye ek **AI-assisted learning project** hai. Code AI ki madad se likha gaya hai aur main
> isko line-by-line samajhkar chalata hoon — isliye har file me Hinglish comments hain.

![Dashboard](docs/dashboard.png)

Payment ke baad (balance clear ho jata hai):

![Payment](docs/payment.png)

---

## 1. Kya kya hai isme

- **Login / Register** — BCrypt password hashing + JWT token
- **Groups** — group banao, members add karo (sirf members hi group ka data dekh sakte hain)
- **Expenses** — kisi ne paisa paya, kis-kis ke beech split hua (barabar split)
- **Balances** — har banda plus/minus me kitna hai
- **Settle up** — "Priya, Rahul ko ₹906.66 de" jaisi chhoti list (kam se kam transfers)
- **Payment** — Razorpay test mode se payment, signature verify hone par balance clear
- **H2 database** — koi install nahi karna padta, app band hote hi data chala jata hai

---

## 2. Tech stack (aur kyun)

| Layer | Kya use kiya | Kyun |
|---|---|---|
| Backend | Spring Boot 2.7 (Java 11) | Java 11 par bhi chalta hai, purane laptop me dikkat nahi |
| Database | H2 (in-memory) | Install karna nahi padta; MySQL me badalna 4 line ka kaam hai |
| ORM | Spring Data JPA (Hibernate) | SQL likhne ki zaroorat nahi, method naam se query ban jati hai |
| Security | Spring Security + JJWT | BCrypt hashing + stateless JWT auth |
| Frontend | React 18 + Vite | Component-based UI, fast dev server |
| Payment | Razorpay Orders API (test mode) | REST call + HMAC signature verify, koi extra SDK nahi |

Libraries jaan-boojh kar kam rakhi gayi hain: **Lombok nahi** (getter/setter saaf dikhein),
**Razorpay SDK nahi** (HTTP call aur signature khud likha, taaki flow samajh aaye).

---

## 3. Kaise chalayein (local)

Zaroorat: **JDK 11+**, **Maven**, **Node 18+**

### Ek command wala tarika (recommended)

```bash
# 1. frontend ki build files pehle banao (ye Spring Boot ke static folder me jati hain)
cd frontend
npm install
npm run build
cd ..

# 2. backend chalao (frontend + API dono 8080 par)
mvn spring-boot:run
```

Browser me kholo: **http://localhost:8080**

### Development tarika (hot reload ke saath)

```bash
# Terminal 1 — backend
mvn spring-boot:run

# Terminal 2 — frontend (Vite proxy /api ko 8080 par bhejta hai)
cd frontend
npm run dev        # http://localhost:5173
```

### Demo logins

| Email | Password |
|---|---|
| shashi@example.com | password123 |
| rahul@example.com | password123 |
| priya@example.com | password123 |

Naya account bhi bana sakte ho ("Naya account" tab).

### H2 database browser me dekhna ho

`http://localhost:8080/h2-console` → JDBC URL: `jdbc:h2:mem:expensesplit`, user `sa`, password khali.

---

## 4. Folder structure

```
expense-split-springboot/
├── src/main/java/com/shashi/expensesplit/
│   ├── ExpenseSplitApplication.java     # main() — app yahan se start hoti hai
│   ├── model/                           # database tables (Entity)
│   │   ├── User.java                    # user + BCrypt passwordHash
│   │   ├── Group.java                   # group + members (ManyToMany)
│   │   ├── Expense.java                 # ek kharch
│   │   ├── ExpenseShare.java            # ek kharch ka ek hissa (kis par kitna)
│   │   └── Payment.java                 # settle-up payment (CREATED / PAID)
│   ├── repository/                      # database access (JpaRepository)
│   ├── service/                         # business logic
│   │   ├── ExpenseService.java          # expense add + equal split
│   │   ├── BalanceService.java          # balance + settle-up algorithm
│   │   ├── PaymentService.java          # Razorpay order + signature verify
│   │   └── ApiException.java            # apni exception
│   ├── security/
│   │   ├── JwtService.java              # token banana/padhna
│   │   ├── JwtAuthFilter.java           # har request par token check
│   │   ├── SecurityUtils.java           # "abhi kaun logged in hai"
│   │   └── GroupGuard.java              # "is group ka member hai ya nahi"
│   ├── controller/                      # HTTP endpoints
│   ├── dto/                             # request/response classes
│   └── config/                          # SecurityConfig, WebConfig (CORS), DemoDataSeeder
├── src/main/resources/
│   ├── application.properties            # config (DB, JWT secret, Razorpay keys)
│   └── static/                           # React ki build hui files (npm run build se banti hain)
└── frontend/
    └── src/
        ├── App.jsx                       # poora layout + state
        ├── api.js                        # backend calls ek jagah
        ├── format.js                     # ₹ formatting
        └── components/
            ├── AuthScreen.jsx            # login / register
            ├── Sidebar.jsx               # groups + members
            ├── GroupView.jsx             # expenses + naya expense form
            └── BalancePanel.jsx          # balances + settle up + payment
```

### Ek request ka safar (example: expense add karna)

```
React (GroupView.jsx)
  → api.addExpense()            POST /api/groups/1/expenses  (Bearer token)
    → JwtAuthFilter             token check → user set
      → SecurityConfig          /api/** hai to login zaroori
        → GroupController       group ka member hai? (GroupGuard)
          → ExpenseService      validate → amount ko barabar baanto → save
            → ExpenseRepository  H2 me insert
  ← ExpenseDto (JSON)           React state update → UI refresh
```

---

## 5. Database tables

| Table | Kya rakhta hai |
|---|---|
| `app_user` | id, name, email (unique), password_hash |
| `expense_group` | id, name |
| `group_member` | group_id + user_id (ManyToMany ka beech ka table) |
| `expense` | id, group_id, paid_by, description, amount, spent_on |
| `expense_share` | expense_id, user_id, amount (har banda ka hissa) |
| `payment` | id, group_id, from_user, to_user, amount, status, razorpay_order_id, razorpay_payment_id |

---

## 6. API endpoints

`🔓` = bina login, `🔒` = JWT chahiye

| Method | URL | Kya karta hai |
|---|---|---|
| 🔓 POST | `/api/auth/register` | naya account + token |
| 🔓 POST | `/api/auth/login` | email/password → token |
| 🔒 GET | `/api/auth/me` | abhi kaun logged in hai |
| 🔒 GET | `/api/users` | saare users (member add karne ke liye) |
| 🔒 GET | `/api/groups` | sirf mere groups |
| 🔒 POST | `/api/groups` | naya group (aap khud member ban jate ho) |
| 🔒 POST | `/api/groups/{id}/members` | member add (body: `{"userId": 2}`) |
| 🔒 GET | `/api/groups/{id}/expenses` | group ke kharch |
| 🔒 POST | `/api/groups/{id}/expenses` | naya kharch + split |
| 🔒 DELETE | `/api/expenses/{id}` | kharch delete |
| 🔒 GET | `/api/groups/{id}/balances` | balances + settle-up list |
| 🔒 POST | `/api/groups/{id}/payments/order` | payment order banao |
| 🔒 POST | `/api/groups/{id}/payments/verify` | Razorpay signature verify |
| 🔒 POST | `/api/groups/{id}/payments/{pid}/mock-pay` | mock mode me simulate |
| 🔒 GET | `/api/groups/{id}/payments` | payment history |

Naya expense bhejne ka body:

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

## 7. Security kaise kaam karti hai

1. **Password** — `BCryptPasswordEncoder` se hash hota hai. Database me plain password kabhi nahi jata.
   BCrypt har baar naya salt lagata hai, isliye same password ke do hash alag dikhte hain.
2. **Login** — email + password match hone par **JWT** milta hai (`Authorization: Bearer <token>`).
3. **Har request** — `JwtAuthFilter` token ka signature check karta hai aur user ko `SecurityContext` me daal deta hai.
   Session nahi rakhte (stateless) — server ko yaad nahi rakhna padta ki kaun login hai.
4. **Authorization** — `GroupGuard` check karta hai ki aap us group ke member ho.
   Member nahi ho to **403 Forbidden**. Token nahi/galat ho to **401 Unauthorized**.
5. **Payment** — Razorpay ka signature `HMAC_SHA256(order_id + "|" + payment_id, key_secret)`
   apne secret se banakar match karte hain. Match nahi hua to payment PAID nahi hota.

---

## 8. Payment flow (Razorpay test mode)

```
1. User "Pay" dabata hai
2. POST /payments/order      → backend Razorpay par order banata hai (amount paise me)
3. Frontend                  → Razorpay checkout popup khulta hai (test card se pay)
4. POST /payments/verify     → backend signature verify karta hai → payment PAID
5. Balance dobara nikalta hai → udhaar kam ho jata hai
```

**Test keys kaise lagayein:**

1. https://dashboard.razorpay.com par account banao aur **Test Mode** on karo
2. Settings → API Keys → **Generate Test Key**
3. `src/main/resources/application.properties` me daalo:

```properties
razorpay.key.id=rzp_test_xxxxxxxx
razorpay.key.secret=xxxxxxxxxxxxxxxx
```

Test card: `4111 1111 1111 1111`, koi bhi future expiry, koi bhi CVV. **Test mode me asli paisa nahi jata.**

**Keys khali hain to?** App **mock mode** me chalta hai: order fake banta hai aur
"Pay" dabane par payment simulate hota hai (`/mock-pay`). Flow same rehta hai, bas paisa nahi jata —
isse bina account banaye app chalta rehta hai. Asli keys daalte hi app khud Razorpay checkout use karega.

> Test keys bhi git me commit mat karna. Production me inko environment variable se do.

---

## 9. Balance aur settle-up ka math

Har user ka **net**:

```
net = (usne jo paya) − (uska jo hissa bana) + (usne jo settle-up payment kiya) − (usko jo mila)
```

- `net > 0` → usko lena hai (creditor, green)
- `net < 0` → usko dena hai (debtor, red)
- sabka total hamesha **0** hota hai

**Settle-up (greedy):** sabse bade debtor ko sabse bade creditor se milao, jitna chhota amount utna transfer karo,
dono ke balance kam karo, repeat. Isse transfers ki sankhya `n-1` ya usse kam rehti hai.

**Rounding:** ₹1000 ko 3 logon me baantna hai? `1000 / 3 = 333.333...`
Hum `333.33` har ek ko dete hain aur bacha hua `0.01` pehle participant ko — total exact ₹1000.00 rehta hai.
Isliye `BigDecimal` use kiya hai, `double` nahi (`0.1 + 0.2 = 0.30000000000000004` wali problem).

---

## 10. Interview me ye sawaal aa sakte hain (jawab ke saath)

**1. JWT kya hai aur session-based login se kaise alag hai?**
JWT ek signed token hai jisme payload (email, expiry) hota hai. Server secret se signature banata hai.
Session me server ko yaad rakhna padta hai ki kaun logged in hai (memory/DB me), JWT me nahi —
server har request par sirf signature check karta hai. Isliye JWT stateless hai aur multiple servers
ke saath aasan hai. Trade-off: token ko turant "cancel" nahi kar sakte (isliye expiry chhoti rakhte hain).

**2. Password ke liye BCrypt kyun, SHA-256 kyun nahi?**
SHA-256 bahut fast hai — attacker GPU se ek second me arabon hashes try kar sakta hai.
BCrypt jaan-boojh kar slow hai (cost factor 10 = ~100ms per hash) aur har hash me random salt daalta hai,
isliye rainbow table nahi chalti aur brute force bahut mushkil ho jata hai.

**3. `@RestController` aur `@Controller` me kya farq hai?**
`@Controller` view (HTML/JSP) return karta hai. `@RestController` = `@Controller` + `@ResponseBody`,
matlab return value seedha JSON ban kar response body me jati hai — REST API ke liye yahi chahiye.

**4. `@Transactional` kya karta hai?**
Method ke andar hone wale saare DB changes ek hi transaction me chalte hain: sab successful to commit,
beech me exception aayi to sab rollback. `ExpenseService.addExpense()` me expense + uske saare shares
ek saath save hote hain — aadha data kabhi save nahi hota.

**5. Paisa `double` me kyun nahi rakha?**
`double` binary floating point hai, isliye `0.1 + 0.2 = 0.30000000000000004` jaisi galti hoti hai.
Paisa exact hona chahiye, isliye `BigDecimal` (precision 12, scale 2) use kiya aur rounding
`RoundingMode.DOWN` se khud handle ki.

**6. Entity ko seedha JSON kyun nahi bhejte? DTO kyun?**
Entity me Hibernate ke lazy collections hote hain — JSON banate waqt `LazyInitializationException`
ya infinite recursion (User → Group → User → ...) ho sakta hai. DTO se hum decide karte hain ki
bahar kya jayega (password hash kabhi nahi jata), aur API contract entity change hone par nahi tootta.

**7. Lazy vs Eager loading?**
Lazy = jab use karo tab DB se laao; Eager = parent ke saath hi le aao.
`Group.members` Eager rakha hai kyunki UI ko hamesha members chahiye. Lazy se "N+1 query" problem
hoti hai (100 groups ke liye 101 queries), par Eager bhi zyada data la sakta hai — isliye sochkar chunna chahiye.

**8. Balance kaise nikalte ho aur settle-up algorithm kya hai?**
Har user ka net = paya − hissa ± payments. Phir greedy: sabse bada debtor + sabse bada creditor,
jitna chhota amount utna transfer, repeat. Complexity `O(n log n)` sorting ki wajah se,
aur transfers `n-1` ya kam me ho jate hain.

**9. Razorpay signature verification kyun zaroori hai?**
Bina verify ke koi bhi `POST /payments/verify` bhej kar "maine paisa de diya" bol sakta tha.
Razorpay `HMAC_SHA256(order_id + "|" + payment_id, key_secret)` bhejta hai. Hum wahi apne secret se
banakar match karte hain. Secret sirf server ke paas hai, isliye signature fake nahi ban sakta.

**10. 401 aur 403 me farq?**
**401 Unauthorized** = "tum kaun ho, pata nahi" (login karo / token galat).
**403 Forbidden** = "tum kaun ho pata hai, par ye karne ki permission nahi".
Is app me: token nahi → 401, par group ka member nahi → 403.

**11. CORS kya hai aur yahan kyun chahiye?**
Browser ka rule: page jis origin se aaya, wo doosre origin ki API call block kar deta hai
(sirf agar server allow kare to nahi). Dev me React `5173` par hai aur API `8080` par, isliye
`WebConfig` me `5173` ko allow kiya. Production me dono same origin (8080) se aate hain, isliye zaroorat nahi.

**12. Isko production ke liye kya badalna padega?**
H2 ki jagah MySQL/Postgres (`ddl-auto=validate` + Flyway migrations), JWT secret environment variable se,
Razorpay live keys + webhook, rate limiting, password reset flow, aur `/api/users` ko sirf known contacts tak limit karna.

---

## 11. Aage kya add kar sakte hain

- Unequal split (percentage ya exact amount)
- Expense edit (abhi sirf delete hai)
- Receipt image upload
- Group invite link (email se)
- Razorpay **webhook** (payment server-side confirm ho, checkout band hone par bhi)
- Deployment: Render/Railway par backend + Vercel par frontend

---

## 12. Ye project kaise verify kiya gaya

- `mvn package` — build successful
- API test: register/login (200), bina token (401), dusre group ka member (403),
  expense add + equal split, 1000/3 ka rounding, payment order → mock pay → balance clear
- Frontend build (`npm run build`) + browser me login karke expense add aur payment ka flow chalaya
