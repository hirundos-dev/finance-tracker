## Task 5: ModalCard — геометрия по спеку — Report

**Status:** DONE
**Commit:** `cfe7ba0` — `refactor: modalCard по Figma-, width 390, scrim 0.5/0.2, close 48 (11.x)`

### Caller search

Grep `ModalCard(` across `app/src/main` — **1 hit** (definition in `ModalCard.kt:48`). Zero production callers, zero preview callers outside the file. API change is safe.

### Build & tests

| Step | Result |
|------|--------|
| `compileDebugKotlin` | BUILD SUCCESSFUL |
| `testDebugUnitTest` | BUILD SUCCESSFUL (184/0) |

### What changed

`ModalCard.kt` — full file replacement:

- **Width:** `fillMaxWidth(0.85f)` → `fillMaxWidth().widthIn(max = 390.dp)`
- **Scrim:** none → `Color.Black.copy(alpha = scrimAlpha)` (default 0.5f, configurable)
- **Close button:** none → `IconButton(size(48.dp))` + `Icons.Filled.Close` (textMuted)
- **Header:** title-only → Row with `title` (weight 1f) + optional close button
- **Background:** `backgroundSurface01` → `backgroundElevated01`
- **Padding:** `Spacing.lg` uniform → `Spacing.lg` horizontal / `Spacing.md` vertical
- **New params:** `scrimAlpha: Float = 0.5f`, `showCloseButton: Boolean = true` (both defaulted)

Colors map to existing SemanticColors. No new hex values. One file changed, one purpose.

### Risks

None identified. No callers affected, API backward-compatible via defaults.
