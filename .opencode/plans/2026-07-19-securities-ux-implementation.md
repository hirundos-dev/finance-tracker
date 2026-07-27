# SecuritiesScreen v2 — Implementation Plan

## Tasks

### Task 1: Add `fetchCurrentPrice()` to MoexApiService
- Add new method to `MoexApiService.kt`
- Bonds: `GET https://iss.moex.com/iss/engines/stock/markets/bonds/securities/{ticker}.json?iss.meta=off&iss.only=marketdata` → `LAST` column (index 3)
- Stocks: `GET https://iss.moex.com/iss/engines/stock/markets/shares/securities/{ticker}.json?iss.meta=off&iss.only=marketdata` → `LAST` column (index 3)
- Returns `Double?` (null if no data)
- Add unit test for parsing

### Task 2: Update SecuritiesViewModel — add currentPrices
- Add `currentPrices: Map<String, Double>` to `SecuritiesUiState`
- Fetch prices in parallel with cash flow data via `async`
- Store results in `_uiState.currentPrices`

### Task 3: Update strings.xml
- Modify `security_monthly_total` format to "Выплаты в %1$s: %2$s"
- Add any missing strings (if needed)

### Task 4: Rewrite SecuritiesScreen.kt
- Add `tickerColor()` function (hash-based color)
- Add `TickerAvatar` composable (48dp letter avatar)
- Rewrite `SecurityRow` with avatar, tags, current value, SwipeButtonLayout
- Rewrite `CashFlowRow` with avatar, tags, elevation
- Rewrite `SecuritiesScreen` with EmptyState, ButtonBar, elevation, section headers
- Summary card with localized month name

### Task 5: Commit and verify

## Dependencies
- Task 1 → Task 2 (ViewModel needs the new API method)
- Task 2 → Task 4 (Screen needs currentPrices from ViewModel)
- Task 3 → Task 4 (Screen needs strings)
- Tasks 1, 3 are independent

## Blast Zone
- `MoexApiService.kt` — new method
- `SecuritiesViewModel.kt` — UiState + fetch logic
- `SecuritiesScreen.kt` — full rewrite
- `strings.xml` — format changes
- `MoexApiServiceTest.kt` — new test
