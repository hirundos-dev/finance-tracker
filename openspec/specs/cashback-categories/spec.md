# cashback-categories Specification

## Purpose
Справочник кастомных и преднастроенных категорий кешбэка. Позволяет пользователю создать собственную категорию с иконкой и цветом.

## Requirements

### Requirement: Add custom cashback category
Пользователь должен иметь возможность добавить кастомную категорию кешбэка из экрана `AddCashbackScreen`.

#### Scenario: Add custom category with icon and color
- **WHEN** пользователь нажимает «Добавить категорию» в блоке категорий экрана ввода кешбэка
- **THEN** открывается диалог с полем названия, пикером иконок (`availableIcons`) и пикером цветов (`categoryPalette`)
- **WHEN** пользователь вводит непустое уникальное название, выбирает иконку/цвет и нажимает «Сохранить»
- **THEN** создаётся запись в `cashback_categories` с `isCustom = true`, `iconName` и `colorIndex`, `presetKey = ""`
- **THEN** категория появляется в списке для выбора процента

#### Scenario: Prevent duplicate category by name
- **WHEN** пользователь пытается добавить категорию с уже существующим названием (без учёта регистра)
- **THEN** дубль не создаётся, показывается `cashback_category_exists`

#### Scenario: Ignore empty name
- **WHEN** название пустое или состоит только из пробелов
- **THEN** категория не создаётся

### Requirement: Category visual identity
Визуал берётся из БД через `cashbackCategoryIcon`/`cashbackCategoryColors`.

#### Scenario: Use stored icon and color
- **WHEN** категория рендерится в виджете или на экране «Кешбэк»
- **THEN** используются `iconName` и пара из `categoryPalette` по `colorIndex`

#### Scenario: Fallback for legacy/unset
- **WHEN** `colorIndex == -1`
- **THEN** цвет считается по кругу от `id`
- **WHEN** `iconName` пуст/не найден
- **THEN** фолбэк по `presetKey` или `Icons.Default.Category`

### Requirement: Palette consistency
Для категорий кешбэка используется `categoryPalette`, а не `availableColors`.

#### Scenario: Palette source
- **WHEN** рендерится иконка или цвет категории кешбэка
- **THEN** цвет берётся из `categoryPalette`, а не из `availableColors` категорий операций
