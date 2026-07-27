Status: DONE | BLOCKED
Commits: none

## What Changed

**History.kt** — Added `rememberSaveable` + `Saver` imports. Added `transactionTypeSaver` for `TransactionType?`. Replaced 6 `remember` → `rememberSaveable` (type saver for enum, plain for the rest).

**AddTransaction.kt** — Added `rememberSaveable` import. Replaced 3 `remember` → `rememberSaveable` for `inputText`, `selectedCategory`, `showError`.

**EditTransactionScreen.kt** — Added `rememberSaveable` import. Replaced 6 `remember` → `rememberSaveable` for `amount`, `note`, `category`, `selectedDate`, `showDatePicker`, `loaded`. Left `var transaction by remember` unchanged (reloaded from DB via LaunchedEffect).

## Blast Zone Check
All affected types (`String`, `Boolean`, `Long`, `TransactionType?`) are `rememberSaveable`-compatible. Existing `remember` usages (FocusRequester, category maps, LaunchedEffect-reloaded state) are unaffected.

## Risks
None identified. `TransactionType?` saved/restored via `Saver<TransactionType?, String>`. `Long` (selectedDate) is natively supported by Bundle.

## Verification
1. Rotate device on History screen — filter chips and type picker state should persist.
2. Rotate device on AddTransaction screen — input text, selected category, error state should persist.
3. Rotate device on EditTransactionScreen — form fields should persist.
