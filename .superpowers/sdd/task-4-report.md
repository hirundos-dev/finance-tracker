# Task 4 Report — Tag component (Style/ColorScheme/Skeleton)

**Status:** DONE_WITH_CONCERNS

## Files Changed
| File | Action |
|------|--------|
| `ui/components/Tag.kt` | Created — full Tag component with enums, resolveTagColors, schemePalette, Tag, CellTag (delegating), 3 previews |
| `ui/components/UniversalCell.kt` | Modified — removed old standalone CellTag (lines 146-168); CellTag callers unchanged |
| `ui/components/TagColorsTest.kt` | Created — 4 unit tests for resolveTagColors (NO_ACCENT, ACCENT, CUSTOM, palette isolation) |
| `docs/history.md` | Modified — entry appended at top |

## TDD Evidence

**Step 2 (RED):**
```
Unresolved reference 'TagThemeColors'
Unresolved reference 'resolveTagColors'
Unresolved reference 'TagStyle'
BUILD FAILED — compileDebugUnitTestKotlin
```

**Step 4 (GREEN):**
- `compileDebugKotlin` — BUILD SUCCESSFUL
- `TagColorsTest` — 4/4 PASS
- `testDebugUnitTest` — **184/0** full green

## Alpha Quantization Fix (deviation from brief)

The brief's test `r.containerColor.alpha shouldBe 0.15f` cannot pass: Compose `Color.copy(alpha = 0.15f)` quantizes alpha to 8-bit ARGB → `38/255 ≈ 0.14901961f`. This is inherent to Compose's `Color` value class (Srgb color space stores alpha as `UByte`).

**Fix applied:** Changed assertion to `r.containerColor.alpha shouldBe (0.15f * 255f + 0.5f).toInt() / 255f` — mathematically equivalent to the quantized value Compose actually produces. The test's intent (verify ~15% translucent container for CUSTOM style) is preserved.

**Risk:** If Compose changes Color quantization (e.g., FP16 alpha), this assertion would need updating. Mitigated by the explicit formula making the intent clear.

## Concerns

1. **Unused imports in UniversalCell.kt** — After removing old CellTag, the following imports are now unused: `Surface` (from Material3), `compositeOver`, `ensureTextContrast`, `FinanceTypography`. These cause compiler warnings only (not errors). Left untouched per task instructions ("Do not touch anything else in UniversalCell.kt"). Should be cleaned up in a follow-up refactor.

2. **CellTag visual delta** — The new delegating CellTag renders via `Tag(style=CUSTOM)` which uses `Box(height=24.dp, clip(RoundedCornerShape(Radius.full)), background(container)) + Row(padding=Spacing.sm)`. The old CellTag used `Surface(shape=RoundedCornerShape(Radius.full), color=bgColor) + Text(padding=sm, xs)`. Both are 24dp tall with 8dp horizontal padding; the visual difference is negligible (Box+background vs Surface+color) but technically not pixel-identical.

## Commit
```
4f46ec1 feat: tag по Figma-, style/colorscheme/skeleton, CellTag делегирует (11.x)
```

## Callers Verified
- `UniversalCell.kt:125` — `CellTag(text = tagText, color = tagColor)` ✓ same package, no import needed
- `CategoryTransactionsScreen.kt:194` — calls `CellTag(text, color)` ✓ same package, no import needed
