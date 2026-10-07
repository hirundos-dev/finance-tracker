# Дизайн: настоящий Excel-файл (.xlsx) для экспорта/импорта

Дата: 2026-10-07
Статус: утверждён (brainstorming)

## Контекст и проблема

Сейчас обмен данными идёт через CSV (`utils/CSVHelper.kt`) и JSON (`utils/BackupManager.kt`).
CSV — это не «настоящий Excel»: три разнородные секции в одном файле, служебные строки
`sep=;`/`#CATEGORIES`, и открытый дефект **12.29** (инъекция формул: значение вида
`=cmd|'/c calc'!A0` исполняется при открытии файла в Excel/LibreOffice). Владелец хочет,
чтобы и `.xlsx`, и `.csv` работали **в обе стороны**: выгрузить, посмотреть/отредактировать
и залить обратно.

## Решения (утверждены в brainstorming)

1. **Свой минимальный OOXML, без новых зависимостей** (вариант A). `.xlsx` — это ZIP с XML;
   пишем штатным `ZipOutputStream`, читаем `ZipInputStream` + встроенным XML-парсером.
   Apache POI отклонён: тяжёлый, тянет `xmlbeans`/`java.awt`, ломает Android-сборку.
2. **`.xlsx` = три листа**: `Categories`, `Transactions`, `Goals`.
3. **Даты — реальные даты Excel** (serial + формат), чтобы в Excel работали сортировка и
   фильтр. Импорт принимает и настоящую дату, и наш текстовый формат.
4. **CSV остаётся рабочим в обе стороны**; попутно закрываем 12.29 (нейтрализация формул)
   и 12.28 (значение с переводом строки).

## 1. Формат `.xlsx`

Минимальный OOXML-пакет (ZIP-записи):

- `[Content_Types].xml`
- `_rels/.rels`
- `xl/workbook.xml` — три листа в порядке Categories → Transactions → Goals
- `xl/_rels/workbook.xml.rels` — связи `r:id` → файлы листов
- `xl/worksheets/sheet1.xml` … `sheet3.xml`
- `xl/styles.xml` — один кастомный numFmt для дат
- `docProps/core.xml`, `docProps/app.xml` — минимальные

Листы и колонки (первая строка — заголовки, ровно как имена ниже):

| Лист | Колонки |
|---|---|
| `Categories` | name, type, keywords, iconName, colorIndex |
| `Transactions` | date, type, category, amount, note |
| `Goals` | name, keyword, targetAmount, iconName, colorIndex, initialAmount |

Типы ячеек:

- Текст — **inline string**: `<c r="A2" t="inlineStr"><is><t xml:space="preserve">…</t></is></c>`.
  Значения экранируются (`& < > "`, управляющие символы). Поскольку это строки, Excel их
  **не** исполняет как формулы — инъекция для `.xlsx` отсутствует by design (в т.ч. для
  заметок вида `=…`).
- Числа (`amount`, `targetAmount`, `colorIndex`, `initialAmount`) — числовые ячейки `<v>`.
- Даты — числовая ячейка со стилем `s="1"` (numFmt `yyyy-mm-dd hh:mm:ss.000`).

## 2. Дата: serial ↔ epoch millis

- База отсчёта — `1899-12-30T00:00` (локальное время, `ZoneId.systemDefault()`), как в 1900-системе Excel.
- Запись: `serial = nanos(Duration.between(base, wallDateTime)) / 86_400_000_000_000.0`.
- Чтение: `days = floor(serial)`, `frac = serial - days`,
  `wall = base.plusDays(days).plusNanos(round(frac * 86_400_000_000_000))`,
  затем `wall.atZone(systemDefault()).toInstant().toEpochMilli()`.
- Современные даты лежат правее «фантомного» 1900-02-29, поэтому коррекция не требуется;
  для serial < 60 (до 1900-03-01) при чтении учитываем сдвиг на один день.
- Оба конца используют локальную зону — wall-clock время сохраняется (как в CSV `parseDate`).

## 3. Компоненты

- **Новый `utils/XlsxHelper.kt`**
  - `exportToXlsx(context, categories, transactions, goals): String?` — по образцу
    `CSVHelper.exportToCSV`: имя `backup_<epochMillis>.xlsx`, MediaStore `Downloads/marle`,
    MIME `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, старый путь
    `Environment.DIRECTORY_DOWNLOADS` для API < Q; возврат имени файла или `null`.
  - `importFromXlsx(inputStream): BackupData`.
  - **Чистая (де)сериализация отделена от Android-IO** и вынесена в отдельные сущности
    (`XlsxSerializer` — списки → `ByteArray`; `XlsxParser` — байты → `BackupData`), чтобы
    round-trip гонялся JVM-тестами без эмулятора. `XlsxHelper` — только файловый ввод/вывод
    и вызовы сериализатора/парсера. (В `CSVHelper` IO и парсинг смешаны — здесь разводим.)
- **`BackupViewModel`**
  - `isExportingXLSX: StateFlow<Boolean>`, `exportXLSX()` (симметрично `exportCSV()`),
  - в `detectAndParse`: ветка `.xlsx` **перед** CSV/JSON по магии `PK\x03\x04` + наличию
    записи `xl/`.
- **`BackupScreen`**
  - `PendingExport.XLSX`, третья кнопка «Экспорт Excel» (`PRIMARY`), `enabled`-условие как у CSV.
- **Строки** — ru/en (`settings_export_xlsx` и т.п.), паритет локалей сохраняется.

## 4. Импорт `.xlsx` (устойчивость к реальному Excel)

- Разбор пакета: `xl/workbook.xml` (порядок и имена листов) + `xl/_rels/workbook.xml.rels`
  (имя файла листа по `r:id`), чтобы не зависеть от `sheet1/sheet2` и порядка листов.
- `xl/sharedStrings.xml` — обязателен: настоящий Excel пишет общие строки, а не inline.
  Поддержать `t="s"` (индекс в sharedStrings), `t="inlineStr"`, `t="str"` (результат формулы).
- Колонки сопоставляем **по заголовку** первой строки (без учёта регистра), а не по позиции —
  перестановка колонок в Excel не ломает импорт. Неизвестные колонки игнорируются.
- Для колонки `date`: числовая ячейка → serial-конвертация (п. 2), строковая → наш формат
  (`dd.MM.yyyy HH:mm:ss.SSS`, затем без мс, затем legacy `dd.MM.yyyy HH:mm`).
- Битые строки не роняют импорт: идут в `BackupData.errors` (как в CSV), механику
  «пропущено строк: N» переиспользуем.
- Если среди листов нет ни одного из трёх узнаваемых — бросаем
  `IllegalArgumentException("Not a marle file")` (зеркало CSV-проверки `sectionsFound == 0`),
  чтобы режим RESTORE не очистил базу по чужому файлу.

## 5. CSV: закрываем 12.28 и 12.29

- **12.29 (инъекция формул):** на экспорте значение, начинающееся с `= + - @`, пишется с
  ведущим `'`; на импорте одиночный ведущий `'` снимается. Round-trip не страдает.
- **12.28 (перевод строки):** импорт читает **запись целиком** (учёт кавычек при переносе
  строки), а не `readLines()`. Формат CSV (секции, `sep=;`) не меняется.

## 6. Совместимость

- Старые `.csv` и `.json` читаются без изменений — ветки в `detectAndParse` сохранены.
- Старые версии приложения `.xlsx` не прочтут — это новый формат, ожидаемо.
- JSON остаётся внутренним полным бэкапом и не меняется; БД и модель данных не трогаем.

## 7. Затрагиваемые файлы

- New: `utils/XlsxHelper.kt` (+ чистая де/сериализация), тесты `XlsxRoundTripTest`.
- Modify: `utils/CSVHelper.kt` (12.28, 12.29), `viewmodels/BackupViewModel.kt`,
  `screens/BackupScreen.kt`, `res/values/strings.xml`, `res/values-en/strings.xml`.
- Modify (тесты): CSVHelper-тесты (escape/unescape, multiline), `BackupViewModelTest`
  (распознавание xlsx).

## 8. Тестирование

- **JVM (unit):** xlsx writer→reader round-trip (все поля, пустые списки, символы `; " \n`,
  ведущий `=`, граничные суммы); корректность даты (serial → epoch millis, мс); CSV
  escape/unescape формул; CSV multiline-импорт; `detectAndParse` распознаёт xlsx по магии.
- **Ручная:** экспорт `.xlsx` → открыть и **пересохранить** в Excel и Google Sheets →
  импорт обратно (проверка sharedStrings и переноса колонок).

## 9. Риски

- Reader должен переваривать файл, пересохранённый настоящим Excel (sharedStrings, стили) —
  иначе смысл формата теряется. Минимизируем сопоставлением по заголовку и разбором rels.
- Точность date-serial и часовой пояс — покрываем unit-тестом на round-trip до миллисекунд.
- Свой OOXML-код (~writer 150–200, reader 200–300 строк) — отвечаем за краевые случаи сами;
  контракт ограничен: файлы, которые пишем мы, и пересохранённые Excel/Sheets.

## 10. Вне scope

- Apache POI и любые новые библиотеки.
- Изменение формата JSON, БД, модели данных.
- `.xls` (старый бинарный формат) и `.ods`.
- Редактирование данных внутри приложения после импорта — только merge/restore, как сейчас.