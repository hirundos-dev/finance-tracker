# Securities Portfolio Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add experimental screen in Settings where user can track MOEX bonds/stocks and view projected cash flow (coupons, amortizations, dividends) for the current month.

**Architecture:** OkHttp + org.json for MOEX ISS API. Room for local persistence. MVVM with UDF. Isolated from main app via Settings entry point.

**Tech Stack:** Kotlin, Jetpack Compose, Room, Hilt, Coroutines, Flow, OkHttp 4.12.0, org.json

## Global Constraints

- minSdk: 26, compileSdk/targetSdk: 36, Kotlin 2.0.20, Java 11
- Gradle 9.3.1, AGP 8.13.2, KSP 2.0.20-1.0.25
- Room 2.6.1, Hilt 2.52
- All strings in `res/values/strings.xml`, no hardcoding
- Follow existing MVVM/UDF patterns, one ViewModel per screen
- No JAVA_HOME locally — cannot run `./gradlew` commands
- Database version 10, 9 migrations (1→10)
- CancellationException must be re-thrown in catch blocks

---

## File Structure

### New Files (8)

| File | Layer | Purpose |
|------|-------|---------|
| `app/src/main/java/.../data/Security.kt` | Entity | Room entity + SecurityType enum |
| `app/src/main/java/.../data/SecurityDao.kt` | DAO | CRUD + queries |
| `app/src/main/java/.../data/SecurityRepository.kt` | Interface | Repository contract |
| `app/src/main/java/.../data/SecurityRepositoryImpl.kt` | Impl | Room operations |
| `app/src/main/java/.../data/MoexApiService.kt` | Network | OkHttp + org.json API calls |
| `app/src/main/java/.../viewmodels/SecuritiesViewModel.kt` | ViewModel | StateFlow + business logic |
| `app/src/main/java/.../screens/SecuritiesScreen.kt` | UI | List + cash flow summary |
| `app/src/main/java/.../screens/AddSecurityScreen.kt` | UI | Add form |

### Modified Files (7)

| File | Change |
|------|--------|
| `gradle/libs.versions.toml` | Add okhttp version + library |
| `app/build.gradle.kts` | Add okhttp dependency, move org.json to implementation |
| `navigation/Screen.kt` | Add Experimental, Securities, AddSecurity routes |
| `navigation/NavGraph.kt` | Add composables for new screens |
| `screens/SettingsScreen.kt` | Add "Экспериментально" button |
| `data/FinanceDatabase.kt` | Add Security entity, bump version 11, MIGRATION_10_11 |
| `di/AppModule.kt` | Add SecurityDao, SecurityRepository, MoexApiService providers |
| `res/values/strings.xml` | Add new string resources |

### Test Files (3)

| File | Purpose |
|------|---------|
| `app/src/test/.../data/MoexApiServiceTest.kt` | Parse bond/stock JSON, filter by month |
| `app/src/test/.../viewmodels/SecuritiesViewModelTest.kt` | Add security, load cash flow, errors |
| `app/src/androidTest/.../data/SecurityDaoTest.kt` | CRUD, query by type |

---

## Task 1: Dependencies — OkHttp + org.json

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Add okhttp to version catalog**

In `gradle/libs.versions.toml`, add to `[versions]`:
```toml
okhttp = "4.12.0"
```

Add to `[libraries]`:
```toml
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
```

- [ ] **Step 2: Add okhttp dependency + move org.json to implementation**

In `app/build.gradle.kts`, add inside `dependencies {}`:
```kotlin
implementation(libs.okhttp)
implementation(libs.org.json)
```

Remove the existing `testImplementation(libs.org.json)` line.

- [ ] **Step 3: Verify sync**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (if JAVA_HOME is set)

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts
git commit -m "deps: add okhttp 4.12.0, move org.json to implementation"
```

---

## Task 2: Room Entity + Migration

**Files:**
- Create: `app/src/main/java/.../data/Security.kt`
- Modify: `app/src/main/java/.../data/FinanceDatabase.kt`

**Produces:** `Security` entity, `SecurityType` enum, `MIGRATION_10_11`

- [ ] **Step 1: Create Security entity**

```kotlin
package com.example.financetrackercompose.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SecurityType { BOND, STOCK }

@Entity(tableName = "securities")
data class Security(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ticker: String,
    val name: String,
    val type: SecurityType,
    val quantity: Int,
    val broker: String = "",
    val addedAt: Long = System.currentTimeMillis()
)
```

- [ ] **Step 2: Add Security entity to FinanceDatabase + migration**

In `FinanceDatabase.kt`:

1. Add `Security::class` to `@Database` entities array
2. Bump `version = 11`
3. Add abstract function: `abstract fun securityDao(): SecurityDao`
4. Add `MIGRATION_10_11` in companion object:

```kotlin
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS securities (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                ticker TEXT NOT NULL,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                broker TEXT NOT NULL DEFAULT '',
                addedAt INTEGER NOT NULL
            )""".trimIndent()
        )
    }
}
```

- [ ] **Step 3: Register migration in AppModule**

In `di/AppModule.kt`:
1. Add import: `import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_10_11`
2. Add `MIGRATION_10_11` to the `addMigrations(...)` chain

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/.../data/Security.kt app/src/main/java/.../data/FinanceDatabase.kt di/AppModule.kt
git commit -m "feat: add Security entity + migration 10→11"
```

---

## Task 3: SecurityDao

**Files:**
- Create: `app/src/main/java/.../data/SecurityDao.kt`

**Consumes:** `Security` entity from Task 2

- [ ] **Step 1: Create SecurityDao**

```kotlin
package com.example.financetrackercompose.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityDao {
    @Query("SELECT * FROM securities ORDER BY addedAt DESC")
    fun getAllSecurities(): Flow<List<Security>>

    @Query("SELECT * FROM securities WHERE id = :id")
    suspend fun getById(id: Long): Security?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(security: Security): Long

    @Query("DELETE FROM securities WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM securities")
    suspend fun count(): Int
}
```

- [ ] **Step 2: Provide SecurityDao in AppModule**

In `di/AppModule.kt`, add:
```kotlin
@Provides
fun provideSecurityDao(database: FinanceDatabase): SecurityDao {
    return database.securityDao()
}
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/.../data/SecurityDao.kt di/AppModule.kt
git commit -m "feat: add SecurityDao + DI provider"
```

---

## Task 4: SecurityRepository

**Files:**
- Create: `app/src/main/java/.../data/SecurityRepository.kt`
- Create: `app/src/main/java/.../data/SecurityRepositoryImpl.kt`

**Consumes:** `SecurityDao` from Task 3

- [ ] **Step 1: Create interface**

```kotlin
package com.example.financetrackercompose.data

import kotlinx.coroutines.flow.Flow

interface SecurityRepository {
    fun getAllSecurities(): Flow<List<Security>>
    suspend fun getById(id: Long): Security?
    suspend fun add(security: Security): Long
    suspend fun delete(id: Long)
    suspend fun count(): Int
}
```

- [ ] **Step 2: Create implementation**

```kotlin
package com.example.financetrackercompose.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.util.logging.Level
import java.util.logging.Logger

class SecurityRepositoryImpl(
    private val securityDao: SecurityDao
) : SecurityRepository {

    private val logger = Logger.getLogger(SecurityRepositoryImpl::class.java.name)

    override fun getAllSecurities(): Flow<List<Security>> =
        securityDao.getAllSecurities()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getAllSecurities failed", e); emit(emptyList()) }

    override suspend fun getById(id: Long): Security? {
        try {
            return securityDao.getById(id)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "getById failed", e)
            throw e
        }
    }

    override suspend fun add(security: Security): Long {
        try {
            return securityDao.insert(security)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "add failed", e)
            throw e
        }
    }

    override suspend fun delete(id: Long) {
        try {
            securityDao.deleteById(id)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "delete failed", e)
            throw e
        }
    }

    override suspend fun count(): Int {
        try {
            return securityDao.count()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "count failed", e)
            throw e
        }
    }
}
```

- [ ] **Step 3: Provide in AppModule**

In `di/AppModule.kt`, add:
```kotlin
@Provides
@Singleton
fun provideSecurityRepository(securityDao: SecurityDao): SecurityRepository {
    return SecurityRepositoryImpl(securityDao)
}
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/.../data/SecurityRepository.kt app/src/main/java/.../data/SecurityRepositoryImpl.kt di/AppModule.kt
git commit -m "feat: add SecurityRepository + DI provider"
```

---

## Task 5: MoexApiService

**Files:**
- Create: `app/src/main/java/.../data/MoexApiService.kt`
- Create: `app/src/test/.../data/MoexApiServiceTest.kt`

**Consumes:** OkHttp (Task 1), org.json (Task 1)

- [ ] **Step 1: Write failing test for bond coupon parsing**

```kotlin
package com.example.financetrackercompose.data

import org.json.JSONObject
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoexApiServiceTest {

    private val service = MoexApiService()

    @Test
    fun `parses bond coupons from bondization JSON`() {
        val json = """
        {
            "coupons": {
                "columns": ["isin","name","issuevalue","coupondate","recorddate","startdate","initialfacevalue","facevalue","faceunit","value","valueprc","value_rub","secid","primary_boardid"],
                "data": [
                    ["RU000A1028E3","ОФЗ-ПД 26235",833816503000,"2026-09-16","2026-09-15","2026-03-18",1000,1000,"RUB",29.42,5.9,29.42,"SU26235RMFS0","TQOB"]
                ]
            },
            "amortizations": {
                "columns": ["isin","name","issuevalue","amortdate","facevalue","initialfacevalue","faceunit","valueprc","value","value_rub","data_source","secid","primary_boardid"],
                "data": []
            }
        }
        """.trimIndent()

        val result = service.parseBondization(JSONObject(json), 1)

        assertEquals(1, result.size)
        assertEquals("ОФЗ-ПД 26235", result[0].name)
        assertEquals("2026-09-16", result[0].date)
        assertEquals(29.42, result[0].amountRub, 0.01)
        assertEquals("coupon", result[0].type)
    }

    @Test
    fun `parses bond amortization from bondization JSON`() {
        val json = """
        {
            "coupons": { "columns": [], "data": [] },
            "amortizations": {
                "columns": ["isin","name","issuevalue","amortdate","facevalue","initialfacevalue","faceunit","valueprc","value","value_rub","data_source","secid","primary_boardid"],
                "data": [
                    ["RU000A1028E3","ОФЗ-ПД 26235",833816503000,"2031-03-12",1000,1000,"RUB",100,1000,1000,"maturity","SU26235RMFS0","TQOB"]
                ]
            }
        }
        """.trimIndent()

        val result = service.parseBondization(JSONObject(json), 1)

        assertEquals(1, result.size)
        assertEquals("2031-03-12", result[0].date)
        assertEquals(1000.0, result[0].amountRub, 0.01)
        assertEquals("amortization", result[0].type)
    }

    @Test
    fun `parses stock dividends`() {
        val json = """
        {
            "dividends": {
                "columns": ["secid","isin","registryclosedate","value","currencyid"],
                "data": [
                    ["SBER","RU0009029540","2025-07-18",34.84,"RUB"],
                    ["SBER","RU0009029540","2024-07-11",33.3,"RUB"]
                ]
            }
        }
        """.trimIndent()

        val result = service.parseDividends(JSONObject(json))

        assertEquals(2, result.size)
        assertEquals("SBER", result[0].secid)
        assertEquals("2025-07-18", result[0].date)
        assertEquals(34.84, result[0].amountRub, 0.01)
    }

    @Test
    fun `filters bond cash flow by current month`() {
        val json = """
        {
            "coupons": {
                "columns": ["isin","name","issuevalue","coupondate","recorddate","startdate","initialfacevalue","facevalue","faceunit","value","valueprc","value_rub","secid","primary_boardid"],
                "data": [
                    ["RU000A1028E3","ОФЗ-ПД 26235",833816503000,"2026-07-16","2026-07-15","2026-03-18",1000,1000,"RUB",29.42,5.9,29.42,"SU26235RMFS0","TQOB"],
                    ["RU000A1028E3","ОФЗ-ПД 26235",833816503000,"2026-09-16","2026-09-15","2026-03-18",1000,1000,"RUB",29.42,5.9,29.42,"SU26235RMFS0","TQOB"]
                ]
            },
            "amortizations": { "columns": [], "data": [] }
        }
        """.trimIndent()

        val all = service.parseBondization(JSONObject(json), 1)
        val july = service.filterByMonth(all, year = 2026, month = 7)

        assertEquals(1, july.size)
        assertEquals("2026-07-16", july[0].date)
    }

    @Test
    fun `multiplies amount by quantity`() {
        val json = """
        {
            "coupons": {
                "columns": ["isin","name","issuevalue","coupondate","recorddate","startdate","initialfacevalue","facevalue","faceunit","value","valueprc","value_rub","secid","primary_boardid"],
                "data": [
                    ["RU000A1028E3","ОФЗ-ПД 26235",833816503000,"2026-07-16","2026-07-15","2026-03-18",1000,1000,"RUB",29.42,5.9,29.42,"SU26235RMFS0","TQOB"]
                ]
            },
            "amortizations": { "columns": [], "data": [] }
        }
        """.trimIndent()

        val result = service.parseBondization(JSONObject(json), quantity = 10)

        assertEquals(1, result.size)
        assertEquals(294.2, result[0].amountRub, 0.01)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.data.MoexApiServiceTest"`
Expected: FAIL — class not found

- [ ] **Step 3: Implement MoexApiService**

```kotlin
package com.example.financetrackercompose.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BondCashFlow(
    val name: String,
    val date: String,
    val amountRub: Double,
    val type: String  // "coupon" or "amortization"
)

data class StockDividend(
    val secid: String,
    val date: String,
    val amountRub: Double
)

object MoexApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchBondization(ticker: String): JSONObject = withContext(Dispatchers.IO) {
        val url = "https://iss.moex.com/iss/statistics/engines/stock/markets/bonds/bondization/$ticker.json?iss.meta=off"
        val request = Request.Builder().url(url).build()
        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: throw Exception("Пустой ответ от MOEX")
        JSONObject(body)
    }

    suspend fun fetchDividends(ticker: String): JSONObject = withContext(Dispatchers.IO) {
        val url = "https://iss.moex.com/iss/securities/$ticker/dividends.json?iss.meta=off"
        val request = Request.Builder().url(url).build()
        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: throw Exception("Пустой ответ от MOEX")
        JSONObject(body)
    }

    fun parseBondization(json: JSONObject, quantity: Int): List<BondCashFlow> {
        val result = mutableListOf<BondCashFlow>()

        val coupons = json.optJSONObject("coupons")
        if (coupons != null) {
            val data = coupons.optJSONArray("data") ?: return emptyList()
            for (i in 0 until data.length()) {
                val row = data.getJSONArray(i)
                val coupondate = row.getString(3)
                val valueRub = row.getDouble(9) * quantity
                result.add(BondCashFlow(
                    name = row.getString(1),
                    date = coupondate,
                    amountRub = valueRub,
                    type = "coupon"
                ))
            }
        }

        val amortizations = json.optJSONObject("amortizations")
        if (amortizations != null) {
            val data = amortizations.optJSONArray("data") ?: return result
            for (i in 0 until data.length()) {
                val row = data.getJSONArray(i)
                val amortdate = row.getString(3)
                val valueRub = row.getDouble(9) * quantity
                result.add(BondCashFlow(
                    name = row.getString(1),
                    date = amortdate,
                    amountRub = valueRub,
                    type = "amortization"
                ))
            }
        }

        return result
    }

    fun parseDividends(json: JSONObject): List<StockDividend> {
        val dividends = json.optJSONObject("dividends") ?: return emptyList()
        val data = dividends.optJSONArray("data") ?: return emptyList()
        val result = mutableListOf<StockDividend>()
        for (i in 0 until data.length()) {
            val row = data.getJSONArray(i)
            result.add(StockDividend(
                secid = row.getString(0),
                date = row.getString(2),
                amountRub = row.getDouble(3)
            ))
        }
        return result
    }

    fun filterByMonth(items: List<BondCashFlow>, year: Int, month: Int): List<BondCashFlow> {
        return items.filter { item ->
            val parts = item.date.split("-")
            parts.size == 3 && parts[0].toIntOrNull() == year && parts[1].toIntOrNull() == month
        }
    }

    fun filterDividendsByMonth(items: List<StockDividend>, year: Int, month: Int): List<StockDividend> {
        return items.filter { item ->
            val parts = item.date.split("-")
            parts.size == 3 && parts[0].toIntOrNull() == year && parts[1].toIntOrNull() == month
        }
    }

    suspend fun validateTicker(ticker: String, type: SecurityType): String? {
        return try {
            when (type) {
                SecurityType.BOND -> {
                    val json = fetchBondization(ticker)
                    val coupons = json.optJSONObject("coupons")
                    val data = coupons?.optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        data.getJSONArray(0).getString(1)
                    } else {
                        val amort = json.optJSONObject("amortizations")
                        val aData = amort?.optJSONArray("data")
                        if (aData != null && aData.length() > 0) {
                            aData.getJSONArray(0).getString(1)
                        } else null
                    }
                }
                SecurityType.STOCK -> {
                    val json = fetchDividends(ticker)
                    val dividends = json.optJSONObject("dividends")
                    val data = dividends?.optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        data.getJSONArray(0).getString(0) // secid as name
                    } else null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.data.MoexApiServiceTest"`
Expected: All 5 tests PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/.../data/MoexApiService.kt app/src/test/.../data/MoexApiServiceTest.kt
git commit -m "feat: add MoexApiService + unit tests (bond/stock parsing, filtering)"
```

---

## Task 6: SecuritiesViewModel

**Files:**
- Create: `app/src/main/java/.../viewmodels/SecuritiesViewModel.kt`

**Consumes:** `SecurityRepository` (Task 4), `MoexApiService` (Task 5)

- [ ] **Step 1: Create ViewModel**

```kotlin
package com.example.financetrackercompose.viewmodels

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CashFlowItem(
    val securityName: String,
    val ticker: String,
    val date: String,
    val amountRub: Double,
    val type: String  // "coupon", "amortization", "dividend"
)

data class SecuritiesUiState(
    val securities: List<Security> = emptyList(),
    val cashFlowItems: List<CashFlowItem> = emptyList(),
    val totalMonthlyAmount: Double = 0.0,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SecuritiesViewModel @Inject constructor(
    private val securityRepository: SecurityRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(SecuritiesUiState())
    val uiState: StateFlow<SecuritiesUiState> = _uiState.asStateFlow()

    init {
        loadSecurities()
    }

    private fun loadSecurities() {
        viewModelScope.launch {
            securityRepository.getAllSecurities().collect { securities ->
                _uiState.update { it.copy(securities = securities) }
                fetchCashFlow(securities)
            }
        }
    }

    private fun fetchCashFlow(securities: List<Security>) {
        if (securities.isEmpty()) {
            _uiState.update { it.copy(cashFlowItems = emptyList(), totalMonthlyAmount = 0.0) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val now = LocalDate.now()
                val items = securities.map { security ->
                    async {
                        try {
                            when (security.type) {
                                SecurityType.BOND -> {
                                    val json = MoexApiService.fetchBondization(security.ticker)
                                    val all = MoexApiService.parseBondization(json, security.quantity)
                                    MoexApiService.filterByMonth(all, now.year, now.monthValue)
                                        .map { CashFlowItem(it.name, security.ticker, it.date, it.amountRub, it.type) }
                                }
                                SecurityType.STOCK -> {
                                    val json = MoexApiService.fetchDividends(security.ticker)
                                    val all = MoexApiService.parseDividends(json)
                                    MoexApiService.filterDividendsByMonth(all, now.year, now.monthValue)
                                        .map { CashFlowItem(it.secid, security.ticker, it.date, it.amountRub * security.quantity, "dividend") }
                                }
                            }
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            emptyList()
                        }
                    }
                }.awaitAll().flatten().sortedBy { it.date }

                val total = items.sumOf { it.amountRub }
                _uiState.update {
                    it.copy(cashFlowItems = items, totalMonthlyAmount = total, isLoading = false)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Ошибка загрузки")
                }
            }
        }
    }

    fun addSecurity(ticker: String, type: SecurityType, quantity: Int, broker: String, name: String) {
        viewModelScope.launch {
            try {
                val security = Security(
                    ticker = ticker.trim().uppercase(),
                    name = name,
                    type = type,
                    quantity = quantity,
                    broker = broker.trim()
                )
                securityRepository.add(security)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.security_added), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.security_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun deleteSecurity(security: Security) {
        viewModelScope.launch {
            try {
                securityRepository.delete(security.id)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.security_deleted), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.security_delete_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun refreshCashFlow() {
        val securities = _uiState.value.securities
        fetchCashFlow(securities)
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/.../viewmodels/SecuritiesViewModel.kt
git commit -m "feat: add SecuritiesViewModel"
```

---

## Task 7: Navigation + Settings Entry

**Files:**
- Modify: `app/src/main/java/.../navigation/Screen.kt`
- Modify: `app/src/main/java/.../navigation/NavGraph.kt`
- Modify: `app/src/main/java/.../screens/SettingsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Add routes to Screen.kt**

```kotlin
object Experimental : Screen("experimental", "Экспериментально")
object Securities : Screen("securities", "Ценные бумаги")
object AddSecurity : Screen("add_security")
```

- [ ] **Step 2: Add string resources to strings.xml**

```xml
<!-- Экспериментально -->
<string name="experimental_title">Экспериментально</string>
<string name="experimental_description">Ценные бумаги MOEX: прогноз выплат</string>
<string name="securities_title">Ценные бумаги</string>
<string name="security_added">Бумага добавлена</string>
<string name="security_save_error">Ошибка сохранения</string>
<string name="security_deleted">Бумага удалена</string>
<string name="security_delete_error">Ошибка удаления</string>
<string name="security_ticker_label">Тикер MOEX</string>
<string name="security_ticker_placeholder">SU26235RMFS0, SBER…</string>
<string name="security_type_label">Тип</string>
<string name="security_type_bond">Облигация</string>
<string name="security_type_stock">Акция</string>
<string name="security_quantity_label">Количество</string>
<string name="security_broker_label">Брокер (необязательно)</string>
<string name="security_broker_placeholder">Тинькофф, БКС…</string>
<string name="security_add_button">Добавить</string>
<string name="security_validating">Проверка тикера…</string>
<string name="security_invalid_ticker">Тикер не найден на MOEX</string>
<string name="security_empty_title">Нет бумаг</string>
<string name="security_empty_description">Добавьте первую ценную бумагу</string>
<string name="security_monthly_total">Выплаты в этом месяце: %s</string>
<string name="security_no_payments">Нет выплат в этом месяце</string>
<string name="security_type_coupon">Купон</string>
<string name="security_type_amortization">Амортизация</string>
<string name="security_type_dividend">Дивиденд</string>
```

- [ ] **Step 3: Add "Экспериментально" button to SettingsScreen**

In `SettingsScreen.kt`, add a new Card after the "About" card section:

```kotlin
// After the existing About card, add:
Spacer(modifier = Modifier.height(16.dp))
Card(
    modifier = Modifier
        .fillMaxWidth()
        .clickable { navController.navigate(Screen.Experimental.route) },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
) {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Science,
            contentDescription = null,
            tint = FinanceTheme.colors.textSoft,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.experimental_title), style = FinanceTypography.body1, color = FinanceTheme.colors.textDefault)
            Text(stringResource(R.string.experimental_description), style = FinanceTypography.caption1, color = FinanceTheme.colors.textSoft)
        }
        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = FinanceTheme.colors.textSoft)
    }
}
```

- [ ] **Step 4: Add Experimental + Securities composables to NavGraph**

In `NavGraph.kt`, add inside `NavHost`:

```kotlin
composable(Screen.Experimental.route) {
    // Placeholder — will be replaced in Task 8
    // For now, just navigate to Securities
    navController.navigate(Screen.Securities.route)
}

composable(Screen.Securities.route) {
    val securitiesViewModel = hiltViewModel<SecuritiesViewModel>()
    SecuritiesScreen(
        securitiesViewModel = securitiesViewModel,
        navController = navController
    )
}

composable(Screen.AddSecurity.route) {
    val securitiesViewModel = hiltViewModel<SecuritiesViewModel>()
    AddSecurityScreen(
        securitiesViewModel = securitiesViewModel,
        navController = navController
    )
}
```

Add import: `import com.example.financetrackercompose.viewmodels.SecuritiesViewModel`

- [ ] **Step 5: Commit**

```bash
git add navigation/Screen.kt navigation/NavGraph.kt screens/SettingsScreen.kt res/values/strings.xml
git commit -m "feat: add navigation routes + Settings entry for experimental screen"
```

---

## Task 8: SecuritiesScreen + AddSecurityScreen

**Files:**
- Create: `app/src/main/java/.../screens/SecuritiesScreen.kt`
- Create: `app/src/main/java/.../screens/AddSecurityScreen.kt`

- [ ] **Step 1: Create SecuritiesScreen**

```kotlin
package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.components.CustomNavigationBar
import com.example.financetrackercompose.data.CashFlowItem
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.utils.FormatUtils
import com.example.financetrackercompose.viewmodels.SecuritiesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritiesScreen(
    securitiesViewModel: SecuritiesViewModel,
    navController: NavController
) {
    val uiState by securitiesViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(title = stringResource(R.string.securities_title))
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AddSecurity.route) },
                containerColor = FinanceTheme.colors.accentDefault,
                contentColor = FinanceTheme.colors.textOnAccent
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Monthly total card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.security_monthly_total, FormatUtils.formatMoney(uiState.totalMonthlyAmount)),
                        style = FinanceTypography.body1,
                        color = FinanceTheme.colors.textDefault
                    )
                    if (uiState.cashFlowItems.isEmpty() && !uiState.isLoading) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.security_no_payments),
                            style = FinanceTypography.caption1,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.cashFlowItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.security_no_payments), color = FinanceTheme.colors.textSoft)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.cashFlowItems, key = { "${it.ticker}-${it.date}-${it.type}" }) { item ->
                        CashFlowRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowRow(item: CashFlowItem) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.securityName, style = FinanceTypography.body1, color = FinanceTheme.colors.textDefault)
                Text(item.date, style = FinanceTypography.caption1, color = FinanceTheme.colors.textSoft)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(FormatUtils.formatMoney(item.amountRub), style = FinanceTypography.body1, color = FinanceTheme.colors.successDefault)
                Text(
                    when (item.type) {
                        "coupon" -> stringResource(R.string.security_type_coupon)
                        "amortization" -> stringResource(R.string.security_type_amortization)
                        "dividend" -> stringResource(R.string.security_type_dividend)
                        else -> item.type
                    },
                    style = FinanceTypography.caption1,
                    color = FinanceTheme.colors.textSoft
                )
            }
        }
    }
}
```

- [ ] **Step 2: Create AddSecurityScreen**

```kotlin
package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.components.BackIcon
import com.example.financetrackercompose.components.Button
import com.example.financetrackercompose.components.ButtonSize
import com.example.financetrackercompose.components.ButtonVariant
import com.example.financetrackercompose.components.CustomNavigationBar
import com.example.financetrackercompose.data.MoexApiService
import com.example.financetrackercompose.data.SecurityType
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.viewmodels.SecuritiesViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSecurityScreen(
    securitiesViewModel: SecuritiesViewModel,
    navController: NavController
) {
    var ticker by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SecurityType.BOND) }
    var quantity by remember { mutableStateOf("") }
    var broker by remember { mutableStateOf("") }
    var isValidating by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.securities_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = ticker,
                onValueChange = { ticker = it.uppercase() },
                label = { Text(stringResource(R.string.security_ticker_label)) },
                placeholder = { Text(stringResource(R.string.security_ticker_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.security_type_label), style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == SecurityType.BOND,
                    onClick = { type = SecurityType.BOND },
                    label = { Text(stringResource(R.string.security_type_bond)) }
                )
                FilterChip(
                    selected = type == SecurityType.STOCK,
                    onClick = { type = SecurityType.STOCK },
                    label = { Text(stringResource(R.string.security_type_stock)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it.filter { c -> c.isDigit() } },
                label = { Text(stringResource(R.string.security_quantity_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = broker,
                onValueChange = { broker = it },
                label = { Text(stringResource(R.string.security_broker_label)) },
                placeholder = { Text(stringResource(R.string.security_broker_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (validationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                text = if (isValidating) stringResource(R.string.security_validating) else stringResource(R.string.security_add_button),
                onClick = {
                    if (ticker.isBlank() || quantity.isBlank()) return@Button
                    scope.launch {
                        isValidating = true
                        validationError = null
                        val name = MoexApiService.validateTicker(ticker.trim(), type)
                        if (name != null) {
                            securitiesViewModel.addSecurity(
                                ticker = ticker.trim(),
                                type = type,
                                quantity = quantity.toIntOrNull() ?: 1,
                                broker = broker.trim(),
                                name = name
                            )
                            navController.popBackStack()
                        } else {
                            validationError = "Тикер не найден на MOEX"
                        }
                        isValidating = false
                    }
                },
                variant = ButtonVariant.PRIMARY,
                size = ButtonSize.LARGE,
                enabled = ticker.isNotBlank() && quantity.isNotBlank() && !isValidating,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
```

- [ ] **Step 3: Update Experimental route in NavGraph to actual screen**

Replace the placeholder composable in NavGraph with:
```kotlin
composable(Screen.Experimental.route) {
    val securitiesViewModel = hiltViewModel<SecuritiesViewModel>()
    SecuritiesScreen(
        securitiesViewModel = securitiesViewModel,
        navController = navController
    )
}
```

- [ ] **Step 4: Commit**

```bash
git add screens/SecuritiesScreen.kt screens/AddSecurityScreen.kt navigation/NavGraph.kt
git commit -m "feat: add SecuritiesScreen + AddSecurityScreen"
```

---

## Task 9: Unit Tests — SecuritiesViewModel

**Files:**
- Create: `app/src/test/.../viewmodels/SecuritiesViewModelTest.kt`

- [ ] **Step 1: Create test file**

```kotlin
package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.Security
import com.example.financetrackercompose.data.SecurityRepository
import com.example.financetrackercompose.data.SecurityType
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SecuritiesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: SecurityRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has empty lists`() {
        every { repository.getAllSecurities() } returns flowOf(emptyList())

        val viewModel = SecuritiesViewModel(repository, mockk())

        val state = viewModel.uiState.value
        assertTrue(state.securities.isEmpty())
        assertTrue(state.cashFlowItems.isEmpty())
        assertEquals(0.0, state.totalMonthlyAmount)
    }

    @Test
    fun `loadSecurities updates state with securities list`() {
        val securities = listOf(
            Security(id = 1, ticker = "SU26235RMFS0", name = "ОФЗ-ПД 26235", type = SecurityType.BOND, quantity = 10),
            Security(id = 2, ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 5)
        )
        every { repository.getAllSecurities() } returns flowOf(securities)

        val viewModel = SecuritiesViewModel(repository, mockk())

        val state = viewModel.uiState.value
        assertEquals(2, state.securities.size)
        assertEquals("SU26235RMFS0", state.securities[0].ticker)
    }

    @Test
    fun `addSecurity calls repository`() {
        every { repository.getAllSecurities() } returns flowOf(emptyList())

        val viewModel = SecuritiesViewModel(repository, mockk())

        viewModel.addSecurity("SBER", SecurityType.STOCK, 10, "Тинькофф", "Сбербанк")

        coVerify {
            repository.add(match {
                it.ticker == "SBER" && it.type == SecurityType.STOCK && it.quantity == 10 && it.broker == "Тинькофф"
            })
        }
    }

    @Test
    fun `deleteSecurity calls repository`() {
        every { repository.getAllSecurities() } returns flowOf(emptyList())

        val viewModel = SecuritiesViewModel(repository, mockk())
        val security = Security(id = 42, ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 5)

        viewModel.deleteSecurity(security)

        coVerify { repository.delete(42) }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/test/.../viewmodels/SecuritiesViewModelTest.kt
git commit -m "test: add SecuritiesViewModel unit tests"
```

---

## Task 10: Instrumented Tests — SecurityDao

**Files:**
- Create: `app/src/androidTest/.../data/SecurityDaoTest.kt`

- [ ] **Step 1: Create test file**

```kotlin
package com.example.financetrackercompose.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class SecurityDaoTest {

    private lateinit var database: FinanceDatabase
    private lateinit var dao: SecurityDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            FinanceDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.securityDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertAndGetAll() = runTest {
        val security = Security(ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 10)
        dao.insert(security)

        val all = dao.getAllSecurities().first()
        assertEquals(1, all.size)
        assertEquals("SBER", all[0].ticker)
        assertEquals("Сбербанк", all[0].name)
    }

    @Test
    fun getByIdReturnsCorrectItem() = runTest {
        val id = dao.insert(Security(ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 10))
        val item = dao.getById(id)

        assertEquals("SBER", item?.ticker)
    }

    @Test
    fun getByIdReturnsNullForNonexistent() = runTest {
        val item = dao.getById(999)
        assertNull(item)
    }

    @Test
    fun deleteRemovesItem() = runTest {
        val id = dao.insert(Security(ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 10))
        dao.deleteById(id)

        val all = dao.getAllSecurities().first()
        assertEquals(0, all.size)
    }

    @Test
    fun countReturnsCorrectNumber() = runTest {
        assertEquals(0, dao.count())
        dao.insert(Security(ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 10))
        dao.insert(Security(ticker = "GAZP", name = "Газпром", type = SecurityType.STOCK, quantity = 20))
        assertEquals(2, dao.count())
    }

    @Test
    fun insertWithBroker() = runTest {
        dao.insert(Security(ticker = "SBER", name = "Сбербанк", type = SecurityType.STOCK, quantity = 10, broker = "Тинькофф"))

        val all = dao.getAllSecurities().first()
        assertEquals("Тинькофф", all[0].broker)
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/androidTest/.../data/SecurityDaoTest.kt
git commit -m "test: add SecurityDao instrumented tests"
```

---

## Task 11: Verify + Final Commit

- [ ] **Step 1:** Run `./gradlew assembleDebug` — compilation
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest` — unit tests (MoexApiServiceTest + SecuritiesViewModelTest)
- [ ] **Step 3:** Visual verification: Settings → Экспериментально → Список → Добавить → валидация → выплаты
- [ ] **Step 4:** Update `docs/history.md` with change entry
- [ ] **Step 5:** Final commit if any fixes needed

---

## Summary

| Task | Description | Risk |
|------|-------------|------|
| 1 | Dependencies (OkHttp + org.json) | Minimal |
| 2 | Security entity + migration | Low |
| 3 | SecurityDao | Low |
| 4 | SecurityRepository | Low |
| 5 | MoexApiService + tests | Medium (API response format) |
| 6 | SecuritiesViewModel | Low |
| 7 | Navigation + Settings entry | Low |
| 8 | SecuritiesScreen + AddSecurityScreen | Medium (UI) |
| 9 | ViewModel unit tests | Low |
| 10 | DAO instrumented tests | Low |
| 11 | Verify + commit | — |

**Total new files:** 11 (8 production + 3 test)
**Total modified files:** 7
