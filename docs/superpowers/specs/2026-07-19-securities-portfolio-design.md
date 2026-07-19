# Securities Portfolio — Experimental Feature Design

**Goal:** Allow user to track bonds and stocks on MOEX, view projected cash flow (coupons, amortizations, dividends) for the current month. Verify hypothesis: "Can MOEX ISS API provide useful cash flow data for personal portfolio tracking?"

**Scope:** MVP — add security (ticker + quantity + broker) → show current month payments. No caching, no history, no portfolio analytics.

---

## 1. Dependencies

| Artifact | Version | Why |
|----------|---------|-----|
| `com.squareup.okhttp3:okhttp` | 4.12.0 | HTTP client for MOEX ISS API |
| `org.json:json` | 20231013 | JSON parsing (move from testImplementation to implementation) |

No other new dependencies. Room, Hilt, Coroutines, Compose — already in project.

---

## 2. Data Model

### Room Entity

```kotlin
@Entity(tableName = "securities")
data class Security(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticker: String,          // MOEX secid: SU26235RMFS0, SBER
    val name: String,            // Human name from API: ОФЗ-ПД 26235, Сбербанк
    val type: SecurityType,      // BOND or STOCK
    val quantity: Int,           // Number of units
    val broker: String,          // Broker name (text, no logic yet)
    val addedAt: Long            // Epoch millis
)

enum class SecurityType { BOND, STOCK }
```

### API Response Models (plain data classes, not Room)

```kotlin
data class BondCashFlow(
    val name: String,
    val isin: String,
    val date: String,       // ISO date: "2026-09-16"
    val amountRub: Double,  // Per-unit payment
    val type: String        // "coupon" or "amortization"
)

data class StockDividend(
    val secid: String,
    val date: String,       // registryclosedate
    val amountRub: Double   // Per-share dividend
)
```

---

## 3. API Endpoints

All endpoints are public, no auth required.

### 3.1 Bond Cash Flow

```
GET https://iss.moex.com/iss/statistics/engines/stock/markets/bonds/bondization/{ticker}.json?iss.meta=off
```

Response: `coupons.data` array + `amortizations.data` array.

Relevant columns (by index):
- coupons: `[0]=isin, [1]=name, [3]=coupondate, [9]=value_rub`
- amortizations: `[0]=isin, [1]=name, [3]=amortdate, [9]=value_rub`

### 3.2 Stock Dividends

```
GET https://iss.moex.com/iss/securities/{ticker}/dividends.json?iss.meta=off
```

Response: `dividends.data` array.

Columns: `[0]=secid, [2]=registryclosedate, [3]=value`

### 3.3 Usage Pattern

- **Add security:** 1 API call to validate ticker and fetch name
- **View cash flow:** N parallel calls (1 per security in portfolio)
- **Filtering:** client-side, keep only payments where `date` falls in current month

---

## 4. Navigation

```
Settings (existing screen)
  └─ "Экспериментально" button
       └─ SecuritiesScreen (list of securities + monthly cash flow summary)
            └─ FAB "+"
                 └─ AddSecurityScreen (form: ticker, type, quantity, broker)
```

### New Routes in Screen.kt

```kotlin
object Experimental : Screen("experimental", "Экспериментально")
object Securities : Screen("securities", "Ценные бумаги")
object AddSecurity : Screen("add_security")
```

---

## 5. Screens

### 5.1 SecuritiesScreen

**Layout:**
- Top: Card with summary — "Выплаты в этом месяце: XX XXX ₽"
- Below: LazyColumn of cash flow items sorted by date (grouped by security)
- Each item: date, security name, type icon (coupon/amortization/dividend), amount
- FAB: "+" → AddSecurityScreen

**Empty state:** "Добавьте первую ценную бумагу"

**Loading state:** CircularProgressIndicator while fetching from API

**Error state:** Snackbar with retry

### 5.2 AddSecurityScreen

**Form fields:**
- Ticker (OutlinedTextField, uppercase transformation)
- Type (SegmentedButton: Облигация / Акция)
- Quantity (OutlinedTextField, number keyboard)
- Broker (OutlinedTextField, optional)

**Save flow:**
1. Validate ticker — 1 API call (bondization or dividends endpoint)
2. If valid → fetch name from response → save to Room → navigate back
3. If invalid → show error "Тикер не найден на MOEX"

---

## 6. Architecture

### Files to Create

| File | Layer | Purpose |
|------|-------|---------|
| `data/Security.kt` | Entity | Room entity + enum |
| `data/SecurityDao.kt` | DAO | CRUD operations |
| `data/SecurityRepository.kt` | Interface | Repository contract |
| `data/SecurityRepositoryImpl.kt` | Impl | Room operations |
| `data/MoexApiService.kt` | Network | OkHttp + org.json API calls |
| `viewmodels/SecuritiesViewModel.kt` | ViewModel | StateFlow + business logic |
| `screens/SecuritiesScreen.kt` | UI | List + cash flow summary |
| `screens/AddSecurityScreen.kt` | UI | Add form |

### Files to Modify

| File | Change |
|------|--------|
| `build.gradle.kts` | Add okhttp dependency, move org.json to impl |
| `navigation/Screen.kt` | Add 3 new routes |
| `navigation/NavGraph.kt` | Add composables for new screens |
| `screens/SettingsScreen.kt` | Add "Экспериментально" button |
| `FinanceDatabase.kt` | Add Security entity, bump version 10→11, migration |
| `AppModule.kt` | Add SecurityDao + SecurityRepository providers |

---

## 7. Database Migration

```kotlin
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS securities (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                ticker TEXT NOT NULL,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                broker TEXT NOT NULL DEFAULT '',
                addedAt INTEGER NOT NULL
            )
        """.trimIndent())
    }
}
```

---

## 8. Error Handling

| Scenario | Handling |
|----------|----------|
| No internet | Snackbar "Нет подключения", retry button |
| Invalid ticker | "Тикер не найден на MOEX" on AddSecurityScreen |
| API error (500, timeout) | Snackbar with error, retry |
| Empty portfolio | "Добавьте первую ценную бумагу" |
| No payments this month | "Нет выплат в этом месяце" |

---

## 9. Testing

### Unit Tests (new)

- `MoexApiServiceTest` — parse bondization JSON, parse dividends JSON, filter by month
- `SecuritiesViewModelTest` — add security, load cash flow, error states

### Instrumented Tests (new)

- `SecurityDaoTest` — CRUD, query by type

---

## 10. Out of Scope (future iterations)

- Caching API responses in Room
- Historical cash flow (past months)
- Portfolio value tracking (live prices)
- Export/reporting
- Dividend yield calculation
- Tax estimation by broker
