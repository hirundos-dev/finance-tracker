# Цвета

Две коллекции по 165 переменных: 72 примитива `simple/*` + 59 семантических
`semantic/*` + 34 дополнительных `additional/*`.
Значения ниже сняты из файла Figma напрямую.

## Палитра `simple/*`

Примитивы в фичах не используются — только через семантику. Оттенки сгруппированы
по 10 ступеням (50…900), серая шкала — 12 ступеней.

### Gray

| Токен | light | dark |
|---|---|---|
| `gray/0` | `#ffffff` | `#ffffff` |
| `gray/50` | `#fafafa` | `#fafafa` |
| `gray/100` | `#f5f5f5` | `#f5f5f5` |
| `gray/200` | `#e5e5e5` | `#e5e5e5` |
| `gray/300` | `#cdcdcd` | `#cdcdcd` |
| `gray/400` | `#b3b2b2` | `#b3b2b2` |
| `gray/500` | `#8e8e8e` | `#8e8e8e` |
| `gray/600` | `#5f5e61` | `#5f5e61` |
| `gray/700` | `#424146` | `#424146` |
| `gray/800` | `#2d2c33` | `#2d2c33` |
| `gray/900` | `#1c1b20` | `#1c1b20` |
| `gray/999` | `#111014` | `#111014` |

### Brand

| Токен | light | dark |
|---|---|---|
| `brand/50` | `#f8ffe0` | `#f8ffe0` |
| `brand/100` | `#e9fdb0` | `#edfed1` |
| `brand/200` | `#e1fc95` | `#dbfda5` |
| `brand/300` | `#d9f97a` | `#c8fb75` |
| `brand/400` | `#d2fa5c` | `#b7fa4a` |
| `brand/500` | `#c9f938` | `#a9f927` |
| `brand/600` | `#9dd006` | `#576a38` |
| `brand/700` | `#769317` | `#3a4529` |
| `brand/800` | `#4c6204` | `#2e3522` |
| `brand/900` | `#394902` | `#282b23` |

### Extra (расходы)

| Токен | light | dark |
|---|---|---|
| `extra/50` | `#f2f3ff` | `#f2f3ff` |
| `extra/100` | `#e7e6fe` | `#e1d5fe` |
| `extra/200` | `#d2cefd` | `#cebafc` |
| `extra/300` | `#b2a6fc` | `#b799fb` |
| `extra/400` | `#977bec` | `#946fec` |
| `extra/500` | `#6939f9` | `#6b2efa` |
| `extra/600` | `#541cf9` | `#4e2d9c` |
| `extra/700` | `#3703d3` | `#422d72` |
| `extra/800` | `#2a00a7` | `#34225d` |
| `extra/900` | `#1e0177` | `#261d3b` |

### Success

| Токен | light | dark |
|---|---|---|
| `success/50` | `#f0fff4` | `#f0fff4` |
| `success/100` | `#d8fdea` | `#bffde5` |
| `success/200` | `#96fbc7` | `#73fcc7` |
| `success/300` | `#4bf69e` | `#3ff4ae` |
| `success/400` | `#20ed84` | `#21e99c` |
| `success/500` | `#0cce6b` | `#0ccf84` |
| `success/600` | `#2cab49` | `#2e785b` |
| `success/700` | `#268928` | `#2d5444` |
| `success/800` | `#137307` | `#2c3c35` |
| `success/900` | `#115504` | `#242b28` |

### Error

| Токен | light | dark |
|---|---|---|
| `error/50` | `#fef4f1` | `#fef4f1` |
| `error/100` | `#fdebe9` | `#fed7d0` |
| `error/200` | `#fbd6d0` | `#feb0a4` |
| `error/300` | `#fac1b8` | `#ee9182` |
| `error/400` | `#fc9a8c` | `#ea775a` |
| `error/500` | `#ee6b57` | `#e85b38` |
| `error/600` | `#e8523b` | `#924435` |
| `error/700` | `#e5372b` | `#56352f` |
| `error/800` | `#da2017` | `#3d2a27` |
| `error/900` | `#b51911` | `#2e2625` |

### Info

| Токен | light | dark |
|---|---|---|
| `info/50` | `#f5f7ff` | `#f5f7ff` |
| `info/100` | `#eef0fc` | `#dadaf2` |
| `info/200` | `#ced5f7` | `#c4c4ec` |
| `info/300` | `#94a3eb` | `#a0a0e6` |
| `info/400` | `#6971e2` | `#7575df` |
| `info/500` | `#454fde` | `#4a45de` |
| `info/600` | `#3742df` | `#454294` |
| `info/700` | `#2626db` | `#383766` |
| `info/800` | `#1d1dbd` | `#2f3150` |
| `info/900` | `#1212a1` | `#28293b` |

### Warning

| Токен | light | dark |
|---|---|---|
| `warning/50` | `#fff4db` | `#fff4db` |
| `warning/100` | `#ffecc2` | `#fce6c5` |
| `warning/200` | `#ffe09d` | `#fdd79f` |
| `warning/300` | `#ffd475` | `#ffcb79` |
| `warning/400` | `#fec64a` | `#ffc551` |
| `warning/500` | `#ffb30f` | `#ffc30f` |
| `warning/600` | `#fb9510` | `#79670b` |
| `warning/700` | `#e56f00` | `#584d12` |
| `warning/800` | `#cc5500` | `#423b1a` |
| `warning/900` | `#ae3d00` | `#332f1c` |

## Семантика

59 токенов. Колонка «Kotlin» — имя поля в `SemanticColors` (имена намеренно не
переименовываются под Figma).

| Figma | Kotlin | light | dark |
|---|---|---|---|
| `brand/hard` | `brandHard` | `#4c6204` | `#dbfda5` |
| `brand/default` | `brandDefault` | `#c9f938` | `#a9f927` |
| `brand/soft` | `brandSoft` | `#d9f97a` | `#2e3522` |
| `brand/muted` | `brandMuted` | `#e9fdb0` | `#282b23` |
| `brand/on-brand` | `brandOnDefault` | `#111014` | `#111014` |
| `neutral/default` | `neutralDefault` | `#1c1b20` | `#8e8e8e` |
| `neutral/soft` | `neutralSoft` | `#b3b2b2` | `#5f5e61` |
| `neutral/muted` | `neutralMuted` | `#e5e5e5` | `#2d2c33` |
| `neutral/on-neutral` | `neutralOnDefault` | `#f5f5f5` | `#111014` |
| `support/error/hard` | `errorHard` | `#da2017` | `#feb0a4` |
| `support/error/default` | `errorDefault` | `#ee6b57` | `#e85b38` |
| `support/error/soft` | `errorSoft` | `#fac1b8` | `#3d2a27` |
| `support/error/muted` | `errorMuted` | `#fdebe9` | `#2e2625` |
| `support/error/on-error` | `errorOnDefault` | `#1c1b20` | `#1c1b20` |
| `support/success/hard` | `successHard` | `#137307` | `#73fcc7` |
| `support/success/default` | `successDefault` | `#0cce6b` | `#0ccf84` |
| `support/success/soft` | `successSoft` | `#4bf69e` | `#2c3c35` |
| `support/success/muted` | `successMuted` | `#d8fdea` | `#242b28` |
| `support/success/on-success` | `successOnDefault` | `#1c1b20` | `#1c1b20` |
| `support/info/hard` | `infoHard` | `#1d1dbd` | `#c4c4ec` |
| `support/info/default` | `infoDefault` | `#454fde` | `#4a45de` |
| `support/info/soft` | `infoSoft` | `#94a3eb` | `#2f3150` |
| `support/info/muted` | `infoMuted` | `#eef0fc` | `#28293b` |
| `support/info/on-info` | `infoOnDefault` | `#fafafa` | `#fafafa` |
| `support/warning/hard` | `warningHard` | `#cc5500` | `#fdd79f` |
| `support/warning/default` | `warningDefault` | `#ffb30f` | `#ffc30f` |
| `support/warning/soft` | `warningSoft` | `#ffd475` | `#423b1a` |
| `support/warning/muted` | `warningMuted` | `#ffecc2` | `#332f1c` |
| `support/warning/on-warning` | `warningOnDefault` | `#1c1b20` | `#1c1b20` |
| `support/extra/hard` | `extraHard` | `#2a00a7` | `#cebafc` |
| `support/extra/default` | `extraDefault` | `#6939f9` | `#6b2efa` |
| `support/extra/soft` | `extraSoft` | `#b2a6fc` | `#34225d` |
| `support/extra/muted` | `extraMuted` | `#e7e6fe` | `#261d3b` |
| `support/extra/on-extra` | `extraOnDefault` | `#fafafa` | `#fafafa` |
| `outline/default` | `outlineDefault` | `#e5e5e5` | `#424146` |
| `outline/soft` | `outlineSoft` | `#f5f5f5` | `#2d2c33` |
| `outline/muted` | `outlineMuted` | `#fafafa` | `#1c1b20` |
| `elements/default` | `textDefault` | `#1c1b20` | `#fafafa` |
| `elements/soft` | `textSoft` | `#5f5e61` | `#b3b2b2` |
| `elements/muted` | `textMuted` | `#b3b2b2` | `#424146` |
| `elements/inverted` | `textInverted` | `#fafafa` | `#1c1b20` |
| `background/none` | `backgroundNone` | `#ffffff` 0% | `#111014` 0% |
| `background/surface/01` | `backgroundSurface01` | `#fafafa` | `#111014` |
| `background/surface/02` | `backgroundSurface02` | `#f5f5f5` | `#111014` |
| `background/surface/03` | `backgroundSurface03` | `#e5e5e5` | `#111014` |
| `background/elevated/01` | `backgroundElevated01` | `#ffffff` | `#1c1b20` |
| `background/elevated/02` | `backgroundElevated02` | `#ffffff` | `#2d2c33` |
| `background/elevated/03` | `backgroundElevated03` | `#ffffff` | `#424146` |
| `state-props/disable-bg` | `statePropsDisableBg` | `#f5f5f5` | `#1c1b20` |
| `state-props/disable-сontent` | `statePropsDisableText` | `#cdcdcd` | `#2d2c33` |
| `overlay/brand` | `alphaBrandDefault` | `#c9f938` 16% | `#a9f927` 16% |
| `overlay/static-light/default` | `alphaWhiteDefault` | `#ffffff` 90% | `#ffffff` 90% |
| `overlay/static-light/soft` | `alphaWhiteSoft` | `#ffffff` 50% | `#ffffff` 50% |
| `overlay/static-light/mute` | `alphaWhiteMuted` | `#ffffff` 16% | `#ffffff` 16% |
| `overlay/static-dark/default` | `alphaBlackDefault` | `#111014` 90% | `#111014` 90% |
| `overlay/static-dark/soft` | `alphaBlackSoft` | `#111014` 50% | `#111014` 50% |
| `overlay/static-dark/mute` | `alphaBlackMuted` | `#111014` 16% | `#111014` 16% |
| `static/light` | `staticLight` | `#ffffff` | `#ffffff` |
| `static/dark` | `staticDark` | `#1c1b20` | `#1c1b20` |

Роли и правила применения — [theming.md](theming.md).

## Палитра `additional/*`

17 оттенков по 2 ступени в каждой теме. Это не семантические роли, а набор для
окрашивания сущностей без собственного смысла: категорий, иконок кэшбэка и т.п.
Пара в Figma (`widgetCashback`): подложка `mute`, иконка `soft` — в обеих темах.

| Оттенок | light `soft` | light `mute` | dark `soft` | dark `mute` |
|---|---|---|---|---|
| `ruby` | `#fbbecf` | `#fee6ec` | `#772e49` | `#381521` |
| `carmine` | `#febfc1` | `#ffe6e7` | `#7a2e37` | `#3a1519` |
| `vermilion` | `#fdc1b3` | `#ffe7e1` | `#7a3121` | `#3a170f` |
| `copper` | `#f8c5a5` | `#fde9dc` | `#753800` | `#371a04` |
| `saffron` | `#eccc9c` | `#f8ebd9` | `#654400` | `#301f00` |
| `lichen` | `#dcd39c` | `#f1eed9` | `#564c00` | `#292300` |
| `moss` | `#cbd9a4` | `#eaf0db` | `#455200` | `#1f2602` |
| `fern` | `#b9deb1` | `#e4f2e0` | `#27581c` | `#12290d` |
| `viridian` | `#abe0be` | `#dff3e5` | `#005b33` | `#032b16` |
| `jade` | `#9ee2d0` | `#daf4ec` | `#00594a` | `#002a22` |
| `lagoon` | `#98e1e3` | `#d8f3f4` | `#005759` | `#00292a` |
| `glacier` | `#9bdef1` | `#d9f2fa` | `#005566` | `#002831` |
| `cobalt` | `#a9d8fe` | `#def0ff` | `#004f7e` | `#04253c` |
| `iris` | `#bed1ff` | `#e6edff` | `#334784` | `#17213e` |
| `violet` | `#d2cafe` | `#edeaff` | `#4d3e7f` | `#241d3c` |
| `orchid` | `#e6c3f1` | `#f5e7fa` | `#633670` | `#2e1934` |
| `cerise` | `#f4bfdf` | `#fbe6f2` | `#70305b` | `#35162a` |

В Kotlin — `AdditionalColors` / `AdditionalPalette`
(`core/designsystem/.../theme/AdditionalPalette.kt`). Фичи берут их через
`categoryPalette` (`CategoryColors.lightBackground` = `mute`,
`lightForeground` = `soft` и те же роли в тёмной теме).

Черновик `pal.txt` (удалён 2026-12) предлагал для `ruby`, `iris` и `violet`
третий, более светлый фон: `#fff5f7`, `#f5f8ff`, `#f8f7ff`. В переменных Figma
и в коде такого токена нет — подложка берётся из `mute`. Значения оставлены
здесь как кандидат, в код не переносим.

## Долг макета

- `#1d1b20` — опечатка вместо `gray/900` `#1c1b20`, встречается в нескольких узлах.
  Приводим к `#1c1b20`.
- `#35373b` и `#606b7e` — вне палитры. Ближайшие роли: `elements/default` и
  `elements/soft`. В коде не воспроизводим.
- `#edeeef` — между `gray/100` `#f5f5f5` и `gray/200` `#e5e5e5`, реальный пробел в
  серой шкале. В коде берём `gray/200`.
- `#f7cee7`, `#b1c7ff`, `#e3b56b`, `#6f8400` — старые контентные цвета иконок
  категорий. Заменены на `additional/*`: подложка `mute`, иконка `soft`.
- Цвет тени `#393939` не привязан к переменной — см. [elevation.md](elevation.md).
- `support/extra/*` назван «extra», а не «expense», хотя это полоса расходов.
  Имя сохраняем как в Figma.
- Легаси `specialFightclub*` / `specialSnatch*`, `backgroundSurface04/05`,
  `backgroundElevated04/05`, `alphaBrandSoft/Muted` удалены: в Figma их нет,
  в UI они не использовались. Если понадобятся — сначала появляются в макете.
