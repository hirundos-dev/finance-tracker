# Proposal

## Why

В экране настройки кешбэка `AddCashbackScreen` уже есть возможность добавить собственную категорию кешбэка с выбором иконки и цвета. Нужно зафиксировать это поведение как формальную capability в OpenSpec, чтобы контракт был понятен и проверяем.

## What Changes

- **Новая capability**: `cashback-categories` — добавление и хранение кастомных категорий кешбэка.
- Зафиксировать контракт добавления кастомной категории через `AddCashbackScreen` с пикером иконки и пикером цвета.
- Зафиксировать правила сохранения: дубликаты по имени игнорируются, пустое имя игнорируется.
- Зафиксировать хранение визуала в БД (`iconName`, `colorIndex`) и использование через `cashbackCategoryIcon`/`cashbackCategoryColors`.
- Зафиксировать использование палитры `categoryPalette` для категорий кешбэка.

## Capabilities

### New Capabilities
- `cashback-categories`: Создание кастомной категории кешбэка с выбором иконки и цвета, хранение в `cashback_categories` и использование в UI кешбэка.

### Modified Capabilities
- (none)

## Impact

**Код:** `AddCashbackScreen`, `CashbackViewModel`, `CashbackRepository*`, `CashbackDao`, `CashbackCategory`, `ui/CashbackCategoryVisuals.kt`, `ui/theme/CategoryPalette.kt`.  
**Ресурсы:** `strings.xml` / `strings.xml(en)`.  
**Данные:** Room v15, миграция 14→15.
