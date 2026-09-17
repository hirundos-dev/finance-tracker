# Progress Ledger

## Plan: figma-specs (2026-09-16, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | 411c09a..bc35d7a | approved (Minors: trailing newline Checkbox.kt:115; Spacer 8.dp→Spacing.sm suggestion — to final-review) |
| 2 | DONE | bc35d7a..3bde9d7 | approved with fix (Important: 8.dp→RadioLabelGap const, fix 0f5dc3f; Minors: bg-before-border no-op, no disabled @Preview — to final-review) |
| 3 | DONE | 0f5dc3f..7e2e872 | approved (Minor: offset/alignment coupling pre-existing — вне scope, to final-review) |
| 4 | DONE | 7e2e872..4f46ec1 | approved (deviation: quantized alpha assertion — verified correct; Minors: unused size import Tag.kt:22, 4 dead imports UniversalCell.kt, quantized-alpha const/comment, no trailing newline ×2 — to final-review) |
| 5 | DONE | 4f46ec1..cfe7ba0 | approved (Minor: unused Spacer import ModalCard.kt:9 (from brief), close contentDescription=null a11y — to final-review) |
| 6 | DONE | cfe7ba0..a2dcb9a | approved with fix (Important: double close → conditional onClose, fix 1fbc56a; Minors: trailing newline PanelHeader.kt, DRAG/DOWN_POINT previews missing, DOWN_POINT unused in integration — to final-review) |
| final-review | DONE | 411c09a..f486e46 | APPROVE: initial BLOCKED (1 Important: History period-picker double close) → fixed 0e1dd95 (header→slot) → APPROVE. compile SUCCESS, 184/0. Deferred ×9 recorded in final-review.md; backlog 11.29 (visual verification) + 11.30 (material3 header-slot BOM). Post-plan: инпут-раскатка f486e46 (AppTextField на 4 экранах категорий/целей). |

## Plan: category-donut (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | c951ee8..6db53b4 | approved (Important #1/#2 adjudicated as false positive: РіСЂСѓРїРїР° РїРѕ lowercase(trim) вџ№ РґР»РёРЅС‹ РІРЅСѓС‚СЂРё РіСЂСѓРїРїС‹ РІСЃРµРіРґР° СЂР°РІРЅС‹, РїСЂР°РІРёР»Рѕ В«longest winsВ» РІР°РєСѓСѓРјРЅРѕ; С‚Рё-Р±СЂРµР№Рє В«РїРµСЂРІР°СЏ РІСЃС‚СЂРµС‡РµРЅРЅР°СЏВ» РїРѕРєСЂС‹С‚ С‚РµСЃС‚РѕРј) |
| 2 | DONE | 6db53b4..390551d | approved (Minor: РЅРµС‚ trailing newline РІ DonutChart.kt; РЅРµРёСЃРїРѕР»СЊР·СѓРµРјС‹Рµ РёРјРїРѕСЂС‚С‹ РІ Dashboard.kt) |
| 3 | DONE | 390551d..2c957fc | approved (Important NaN-totalAbs==0 plan-mandated, РЅРµРґРѕСЃС‚РёР¶РёРј: Р°РіСЂРµРіР°С‚РѕСЂ РѕС‚РґР°С‘С‚ emptyList РїСЂРё РЅСѓР»РµРІРѕРј Р·РЅР°РјРµРЅР°С‚РµР»Рµ; Minor: paletteIndex-РёРґРёРѕРјР°; emulator-С‡РµРє РЅРµ РІС‹РїРѕР»РЅСЏР»СЃСЏ вЂ” РЅРµС‚ СЌРјСѓР»СЏС‚РѕСЂР°, Р·Р°С„РёРєСЃРёСЂРѕРІР°С‚СЊ РІ СЂРёСЃРєРё/history) |
| fix-wave | DONE | 2c957fc..0230077 | final-review items: a11y clearAndSetSemantics, sizing 180/180, NoteBucket.isOther, trailing newline, dead imports, +4 С‚РµСЃС‚Р°. РС‚РѕРі: 129 С‚РµСЃС‚РѕРІ, 0 РїР°РґРµРЅРёР№ (РїСЂРѕРІРµСЂРµРЅРѕ РїРѕ XML). Emulator-С‡РµРє РЅРµС‚ вЂ” СЂРёСЃРє Р·Р°С„РёРєСЃРёСЂРѕРІР°РЅ. |

## Plan: donut-v2 (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | db70aac..d98cac2 | approved (clean; Minor: РґРІРѕР№РЅР°СЏ С‚РѕРєРµРЅРёР·Р°С†РёСЏ РІ keyOf-С„РёР»СЊС‚СЂРµ otherAmount Рё labelFor вЂ” negligible, РІ С‚РѕС‡РєСѓ С„РёРЅР°Р»СЊРЅРѕРјСѓ СЂРµРІСЊСЋ) |
| 2 | DONE | d98cac2..6012c73 | approved (Minor: РёР·Р±С‹С‚РѕС‡РЅС‹Р№ function-level @OptIn РЅР° DonutLegendChip РїСЂРё file-level @file:OptIn вЂ” РІ С‚РѕС‡РєСѓ С„РёРЅР°Р»СЊРЅРѕРјСѓ СЂРµРІСЊСЋ) |
| 3 | DONE | 6012c73..f7561ea | approved (docs; СЃР»РµРґ-РєРѕРјРјРёС‚ 7a427b5 Р·Р°РјРµРЅРёР» placeholder-SHA) |
| final-review | DONE | db70aac..7a427b5 | APPROVE: 0 critical/important. Minors (РІСЃРµ optional): M1 keyOf re-С‚РѕРєРµРЅРёР·Р°С†РёСЏ otherAmount; M2 labelFor O(keysГ—notes); M3 redundant @OptIn DonutLegendChip:54; M4 2 doc-РєРѕРјРјРёС‚Р° Task3. 132 С‚РµСЃС‚Р°/0 РїР°РґРµРЅРёР№ (16 suites, XML). Emulator-С‡РµРє РЅРµС‚ в†’ backlog 9.19; totalAbs==0в†’NaN share в†’ backlog 9.20. |
| 3 | DONE | 6012c73..f7561ea | - |

## Plan: donut-to-leaderboard (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | 947f1ce | approved (clean; Minor: pre-existing unused `sp` import + orphan blank lines РІ imports CategoryTransactionsScreen вЂ” Рє final-review) |
| 2 | DONE | b568b07..c600955 | approved (clean, exact spec; 2-commit split justification ok) |
| final-review | DONE | 6964a52..c600955 | APPROVE: 0 critical/important. Minors adjudicated = РѕСЃС‚Р°РІРёС‚СЊ (pre-existing unused `sp` import; orphan blank lines РІ imports) вЂ” РѕС‚РґРµР»СЊРЅС‹Р№ cleanup. 132 С‚РµСЃС‚Р°/0 РїР°РґРµРЅРёР№ (16 suites, XML). Р’РёР·СѓР°Р»СЊРЅРѕ РЅРµ РїСЂРѕРІРµСЂРµРЅРѕ в†’ backlog 9.19; NaN-СЂРёСЃРє СѓСЃС‚СЂР°РЅС‘РЅ СѓРґР°Р»РµРЅРёРµРј DonutCard в†’ backlog 9.20 closed. |
## Plan: launcher-icon-default (2026-09-12, master)
| Task | Status | Commits | Review |
|---|---|---|---|
| 1 | DONE | 11e4536 | approved (plan defect: Task1+3 fold-in, Task3 no-op; Minor trailing newlines deferred) |
| 2 | DONE | dc3f667 | approved (clean, byte-exact; Minor history.md deferred to orchestrator) |
| 3 | DONE (verify-only) | 11e4536 (folded into Task 1) | verified: MainActivity.kt:62 uses fromSummary, no separate commit |
| 4 | DONE | 0d19c78 | approved (152 not 151 verified: old suite had 7 tests; clean UTF-8) |
| 5 | DONE | - | emulator: fresh install → star stays, empty month ON_STOP → enabledComponents={LauncherAliasDefault}, disabled={Happy,Norm,Sad} |
| final-review | DONE | efc185c..e2ca468 | APPROVE (0 crit/imp; Minors: DB-fallback risk + emulator result now in history; enum-manifest name contract unguarded — pre-existing pattern) |
