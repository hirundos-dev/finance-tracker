# Tasks

## 1. Verify data model
- [x] 1.1 Проверить `CashbackCategory` (поля `iconName`, `colorIndex`, `presetKey`, `isCustom`)
- [x] 1.2 Проверить DAO-методы (`insertCategory`, `findCategoryByName`, `updateCategoryVisuals`)
- [x] 1.3 Проверить наличие миграции 14→15 и схему v15

## 2. Verify UI flow
- [x] 2.1 Проверить диалог «Добавить категорию» в `AddCashbackScreen` (поле имени, пикер иконок, пикер цветов)
- [x] 2.2 Проверить вызов `viewModel.addCustomCategory(newCategoryName, newCategoryIcon, newCategoryColor)`
- [x] 2.3 Проверить показ `cashback_category_exists` при дубле

## 3. Verify business logic
- [x] 3.1 Проверить `CashbackViewModel.addCustomCategory` (тримминг, валидация)
- [x] 3.2 Проверить `CashbackRepositoryImpl.addCustomCategory` (поведение при дубле, возврат id)
- [x] 3.3 Убедиться, что пустое имя игнорируется

## 4. Verify visuals
- [x] 4.1 Проверить `cashbackCategoryIcon` и `cashbackCategoryColors` в `CashbackCategoryVisuals.kt`
- [x] 4.2 Проверить использование `categoryPalette` (не `availableColors`)
- [x] 4.3 Проверить отображение в `CategoryAvatar` на экране «Кешбэк» и в виджете бета-обзора

## 5. Verify strings/localization
- [x] 5.1 Проверить `cashback_add_category` в `values/strings.xml` и `values-en/strings.xml`
- [x] 5.2 Проверить `cashback_category_exists`
