# Progress Ledger

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | 1ddadaf | - |
| 2 | DONE | 1ddadaf | - |
| 3 | DONE | 1ddadaf | - |
| 4 | DONE | 1ddadaf | - |
| 5 | DONE | cd167d8 | - |
| 6 | DONE | 1ddadaf, cd167d8 | - |

## Plan: category-donut (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | c951ee8..6db53b4 | approved (Important #1/#2 adjudicated as false positive: группа по lowercase(trim) ⟹ длины внутри группы всегда равны, правило «longest wins» вакуумно; ти-брейк «первая встреченная» покрыт тестом) |
| 2 | DONE | 6db53b4..390551d | approved (Minor: нет trailing newline в DonutChart.kt; неиспользуемые импорты в Dashboard.kt) |
| 3 | DONE | 390551d..2c957fc | approved (Important NaN-totalAbs==0 plan-mandated, недостижим: агрегатор отдаёт emptyList при нулевом знаменателе; Minor: paletteIndex-идиома; emulator-чек не выполнялся — нет эмулятора, зафиксировать в риски/history) |
| fix-wave | DONE | 2c957fc..0230077 | final-review items: a11y clearAndSetSemantics, sizing 180/180, NoteBucket.isOther, trailing newline, dead imports, +4 теста. Итог: 129 тестов, 0 падений (проверено по XML). Emulator-чек нет — риск зафиксирован. |

## Plan: donut-v2 (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | db70aac..d98cac2 | approved (clean; Minor: двойная токенизация в keyOf-фильтре otherAmount и labelFor — negligible, в точку финальному ревью) |
| 2 | DONE | d98cac2..6012c73 | approved (Minor: избыточный function-level @OptIn на DonutLegendChip при file-level @file:OptIn — в точку финальному ревью) |
| 3 | DONE | 6012c73..f7561ea | approved (docs; след-коммит 7a427b5 заменил placeholder-SHA) |
| final-review | DONE | db70aac..7a427b5 | APPROVE: 0 critical/important. Minors (все optional): M1 keyOf re-токенизация otherAmount; M2 labelFor O(keys×notes); M3 redundant @OptIn DonutLegendChip:54; M4 2 doc-коммита Task3. 132 теста/0 падений (16 suites, XML). Emulator-чек нет → backlog 9.19; totalAbs==0→NaN share → backlog 9.20. |
| 3 | DONE | 6012c73..f7561ea | - |

## Plan: donut-to-leaderboard (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | 947f1ce | approved (clean; Minor: pre-existing unused `sp` import + orphan blank lines в imports CategoryTransactionsScreen — к final-review) |
| 2 | DONE | b568b07..c600955 | approved (clean, exact spec; 2-commit split justification ok) |
| final-review | DONE | 6964a52..c600955 | APPROVE: 0 critical/important. Minors adjudicated = оставить (pre-existing unused `sp` import; orphan blank lines в imports) — отдельный cleanup. 132 теста/0 падений (16 suites, XML). Визуально не проверено → backlog 9.19; NaN-риск устранён удалением DonutCard → backlog 9.20 closed. |
