# План: стартовая сумма цели («Уже накоплено»)

Спека: см. обсуждение. Стартовая сумма — только поле отображения/учёта цели,
конвертации и изменения существующих данных нет.

## Решения
- Новое поле `Goal.initialAmount: Double = 0.0`; отображение = `initialAmount` + расходы по ключу.
- Миграция БД 11→12: `ALTER TABLE goals ADD COLUMN initialAmount REAL NOT NULL DEFAULT 0`.
- Старые бэкапы JSON и CSV без поля читаются как 0; запись всегда содержит поле.
- Ввод — необязательное числовое поле на экранах добавления и редактирования цели.

## Чеклист
- [x] `data/Goal.kt` — поле `initialAmount`
- [x] `data/GoalDao.kt` — `updateGoal` с `initialAmount`
- [x] `data/GoalRepositoryImpl.kt` — проброс
- [x] `data/FinanceDatabase.kt` — версия 12 + `MIGRATION_11_12`
- [x] `di/AppModule.kt` — регистрация миграции
- [x] `viewmodels/GoalsViewModel.kt` — `currentAmount` включает стартовую сумму; `addGoal`/`updateGoal`
- [x] `screens/AddGoalScreen.kt`, `screens/EditGoalScreen.kt` — поле «Уже накоплено»
- [x] `screens/GoalTransactionsScreen.kt` — стартовая сумма в шапке
- [x] `utils/BackupManager.kt`, `utils/CSVHelper.kt` — сериализация с обратной совместимостью
- [x] строки ru/en
- [x] тесты: `GoalsViewModelTest`, `GoalDaoTest`, `BackupManagerImportTest`, `CSVHelperImportTest`, `MigrationTest`
- [x] `./gradlew testDebugUnitTest` (348/0), `connectedDebugAndroidTest` (64/0)
- [x] запись в `docs/history.md`

## Итог
Реализовано 2026-10-06.