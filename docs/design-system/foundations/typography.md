# Типографика

Шрифт — **Onest**, один вариативный файл: `core/designsystem/src/main/res/font/onest.ttf`
(в файле есть ось `wght`, поэтому 400/500/600/700 отдельными ресурсами не нужны).

Источник — набор стилей **`[Mobile]`**, 23 стиля: 15 текстовых + 8 числовых.
Остальные наборы в файле есть, но не используются:

| Набор | Статус |
|---|---|
| `[Mobile]` | **используется**, это `FinanceTypography` |
| `[Android]` | не используется: Roboto и другая шкала (H1 28/36, label2 14/20) |
| `[IOS]` | не используется (в нём H3 = 21/28) |
| `[Web]` | не используется |

## Текстовые стили

| Figma | Kotlin | size / line-height | weight | tracking |
|---|---|---|---|---|
| `text/Display` | `display` | 32 / 40 | SemiBold 600 | 0 |
| `text/H1` | `h1` | 28 / 32 | SemiBold 600 | 0 |
| `text/H2` | `h2` | 24 / 32 | SemiBold 600 | 0 |
| `text/H3` | `h3` | 20 / 28 | SemiBold 600 | 0 |
| `text/H4` | `h4` | 18 / 24 | SemiBold 600 | 0 |
| `text/H5` | `h5` | 16 / 24 | SemiBold 600 | 0 |
| `text/H6` | `h6` | 14 / 20 | SemiBold 600 | 0 |
| `text/label1` | `label1` | 16 / 24 | Regular 400 | 0 |
| `text/label1-strong` | `label1_strong` | 16 / 24 | Medium 500 | 0 |
| `text/label2` | `label2` | 14 / 16 | Regular 400 | 0 |
| `text/label2-strong` | `label2_strong` | 14 / 16 | Medium 500 | 0 |
| `text/body1` | `body1` | 16 / 24 | Regular 400 | 0 |
| `text/body2` | `body2` | 14 / 20 | Regular 400 | 0 |
| `text/caption1` | `caption` | 12 / 16 | Regular 400 | 0 |
| `text/caption1-strong` | `caption_strong` | 12 / 16 | Medium 500 | 0 |

## Числовые стили

Для сумм, балансов, счётчиков. Отрицательный tracking обязателен — без него цифры
разъезжаются.

| Figma | Kotlin | size / line-height | weight | tracking |
|---|---|---|---|---|
| `numeric/numberXXXL-strong` | `numberXXXL_strong` | 40 / 40 | Bold 700 | −1.3 |
| `numeric/numberXXL-strong` | `numberXXL_strong` | 28 / 32 | Bold 700 | −1.12 |
| `numeric/numberXL-strong` | `numberXL_strong` | 20 / 28 | SemiBold 600 | −0.9 |
| `numeric/numberL` | `numberL` | 16 / 24 | Regular 400 | −0.8 |
| `numeric/numberL-strong` | `numberL_strong` | 16 / 24 | SemiBold 600 | −0.7 |
| `numeric/numberM` | `numberM` | 14 / 20 | Regular 400 | −0.6 |
| `numeric/numberM-strong` | `numberM_strong` | 14 / 20 | SemiBold 600 | −0.6 |
| `numeric/numberS-strong` | `numberS_strong` | 12 / 16 | SemiBold 600 | −0.4 |

## Долг макета

- В старом макете главного экрана заголовок блока был 21/28 — это `[IOS] H3`.
  Принято 20/28 (`text/H3`), расхождение в 1 sp не воспроизводим.
- Текстовые стили из Figma приходят без tracking; числовые — с отрицательным.
  Если в composable задан свой `letterSpacing`, он перекрывает стиль — так делать нельзя.
