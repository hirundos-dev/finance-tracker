# Дизайн-система Marle

Markdown-справочник по токенам и компонентам. Единственная цель — чтобы значение
можно было найти и поправить руками, без похода в Figma.

## Источник

Figma: файл **Palka UI** (`list_files` → `fileKey`, он меняется между подключениями).
Четыре коллекции переменных:

| Коллекция | Переменных | Что содержит |
|---|---|---|
| `typograthy` | 37 | размеры, line-height, веса, family |
| `numbers` | 74 | шкалы spacing / borderRadius / borderWidth / opacity |
| `🌑 color-dark` | 131 | 72 примитива `simple/*` + 59 семантических, режим dark |
| `🔆 color-light` | 131 | те же 131, режим light |

Плюс стили: 92 текстовых (4 набора по 23), 8 эффектов (тени), 2 заливки, 6 сеток.

## Разделы

| Файл | О чём |
|---|---|
| [foundations/colors.md](foundations/colors.md) | палитра и семантика, роли, долг макета |
| [foundations/typography.md](foundations/typography.md) | набор `[Mobile]`, 23 стиля |
| [foundations/spacing.md](foundations/spacing.md) | шкалы `numbers` |
| [foundations/elevation.md](foundations/elevation.md) | тени |
| [foundations/theming.md](foundations/theming.md) | light/dark, правила ролей, on-цвета |
| [tooling.md](tooling.md) | как обновлять токены, соответствие Kotlin ↔ Figma |
| [best-practices.md](best-practices.md) | что можно и что нельзя |

Каталог компонентов — [`components/README.md`](components/README.md), по одному файлу
на компонент: анатомия, токены, состояния.

Спека по фиче «Цели» — [`screens/goals/README.md`](screens/goals/README.md):
экраны, компоненты, бизнес-логика, бэкапы и принятые решения.

## Правила ведения

1. Значение токена меняется **сначала в Figma**, потом здесь, потом в Kotlin. Обратный
   порядок допустим только для фикса бага.
2. Hex и dp пишем как в Figma — без округлений «на глаз».
3. Имена Kotlin-полей не подгоняем под Figma: в таблицах есть колонка соответствия.
4. Спорное или сломанное в макете — в раздел «Долг макета» того файла, к которому
   относится. Не молча.
5. Компонент без описанных состояний — недокументированный компонент.
