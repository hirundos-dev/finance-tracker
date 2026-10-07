# План: настоящий Excel (.xlsx) в обе стороны + починка CSV

Спека: `docs/superpowers/specs/2026-10-07-xlsx-export-import-design.md`.
Итог: `.xlsx` и `.csv` работают и на экспорт, и на импорт; JSON-бэкап не трогаем.
Новых библиотек нет — `.xlsx` собираем из ZIP + XML штатными средствами JDK.

## Архитектура

- Чистая (де)сериализация xlsx без Android: `XlsxWriter` (списки → `ByteArray`) и
  `XlsxReader` (`ByteArray` → `BackupData`). Их гоняют JVM-тесты.
- `XlsxHelper` — только файловый ввод/вывод (MediaStore/Downloads) как у `CSVHelper`.
- `BackupViewModel.detectAndParse` получает ветку xlsx по магическим байтам `PK`.
- CSV остаётся текстовым форматом; правим две вещи: нейтрализацию формул (12.29) и
  чтение записи с переводом строки внутри кавычек (12.28).

## Решения из спеки (не пересматривать)

- 3 листа: `Categories` (name,type,keywords,iconName,colorIndex),
  `Transactions` (date,type,category,amount,note),
  `Goals` (name,keyword,targetAmount,iconName,colorIndex,initialAmount).
- Текст — inline string (`t="inlineStr"`); числа — числовые ячейки; даты — serial со стилем.
- База дат Excel — `1899-12-30T00:00` локально; для serial `< 60` коррекция на «фантомный»
  1900-02-29 (`dayOffset = serialDay + 1`).
- Нейтрализация CSV: экспорт текстового поля, начинающегося с `= + - @`, получает ведущий `'`;
  импорт снимает `'`, только если следом стоит `= + - @`. Числовые поля не трогаем.
- Импорт xlsx терпим к реальному Excel: sharedStrings, перестановка колонок по заголовку,
  битые строки → `errors`; ни одного знакомого листа → `IllegalArgumentException`.

## Команды проверки (Windows)

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; ./gradlew testDebugUnitTest
# одиночный класс:
$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; ./gradlew testDebugUnitTest --tests "*ExcelDateTest"
```

---

## Task 1 — `ExcelDate` (serial ↔ epoch millis)

**Файлы**
- создать `app/src/main/java/com/example/marle/utils/ExcelDate.kt`
- создать `app/src/test/java/com/example/marle/utils/ExcelDateTest.kt`

**Интерфейс**
```kotlin
internal object ExcelDate {
    fun toSerial(epochMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Double
    fun fromSerial(serial: Double, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long
}
```
- `toSerial`: `wall = Instant.ofEpochMilli(x).atZone(zone).toLocalDateTime()`;
  `nanos = Duration.between(LocalDateTime.of(1899,12,30,0,0), wall).toNanos()`;
  вернуть `nanos / 86_400_000_000_000.0`.
- `fromSerial`: `d = floor(serial)`; `dayOffset = if (d < 60) d + 1 else d`;
  `wall = LocalDateTime.of(1899,12,30,0,0).plusDays(dayOffset.toLong())
   .plusNanos(Math.round((serial - floor(serial)) * 86_400_000_000_000.0))`;
  вернуть `wall.atZone(zone).toInstant().toEpochMilli()`.
- `NANOS_PER_DAY = 86_400_000_000_000L`.

**Тесты (сначала — падают)**
1. `toSerial` для `1900-03-01T00:00Z` с зоной UTC == `61.0`.
2. `toSerial(0L, UTC)` для epoch 0 → `Instant.EPOCH` = 1970-01-01 → serial ≈ 25569.0.
3. Round-trip: для `0L`, `Instant.parse("2026-07-17T11:30:45.123Z").toEpochMilli()` и
   `System.currentTimeMillis()`: `fromSerial(toSerial(x, UTC), UTC) == x` (допуск 0 — мс
   представимы, но округление double может дать ±1 мс; если флапнет — ассертить `abs(diff) <= 1`).
4. serial `61.0` c UTC → `Instant.parse("1900-03-01T00:00:00Z").toEpochMilli()`.

**Коммит:** `feat: ExcelDate serial<->epoch для xlsx`

---

## Task 2 — `XlsxWriter`

**Файлы**
- создать `app/src/main/java/com/example/marle/utils/XlsxWriter.kt`
- создать `app/src/test/java/com/example/marle/utils/XlsxWriterTest.kt`
- создать `app/src/test/java/com/example/marle/utils/XlsxTestFixtures.kt` (хелперы для тестов)

**Интерфейс**
```kotlin
object XlsxWriter {
    fun write(
        categories: List<com.example.marle.data.Category>,
        transactions: List<com.example.marle.data.Transaction>,
        goals: List<com.example.marle.data.Goal> = emptyList()
    ): ByteArray
}
```

**Состав ZIP-записей** (в этом порядке): `[Content_Types].xml`, `_rels/.rels`,
`docProps/core.xml`, `docProps/app.xml`, `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`,
`xl/styles.xml`, `xl/worksheets/sheet1.xml` (Categories), `sheet2.xml` (Transactions),
`sheet3.xml` (Goals).

- `workbook.xml`: `<sheet name="Categories" sheetId="1" r:id="rId1"/>` … Goals rId3.
- `workbook.xml.rels`: rId1→`worksheets/sheet1.xml`, rId2→`sheet2.xml`, rId3→`sheet3.xml`,
  rId4→`styles.xml`.
- `styles.xml`: один `numFmt numFmtId="164" formatCode="yyyy-mm-dd hh:mm:ss.000"`;
  `cellXfs` из двух `xf`, второй ссылается на 164 (`applyNumberFormat="1"`).
- Лист: `<worksheet xmlns="…/main"><sheetData><row r="1">…</row>…</sheetData></worksheet>`.
- Ячейки:
  - текст: `<c r="{ref}" t="inlineStr"><is><t xml:space="preserve">{escaped}</t></is></c>`
  - число: `<c r="{ref}"><v>{plainNumber}</v></c>`
  - дата: `<c r="{ref}" s="1"><v>{serial}</v></c>`
- `xmlEscape`: `& → &amp;`, `< → &lt;`, `> → &gt;`, `" → &quot;`; управляющие `< 0x20`
  (кроме `\t \n \r`) выбрасываем.
- Числа: `java.math.BigDecimal(amount).stripTrailingZeros().toPlainString()` для `Double`;
  `colorIndex` — как есть. Serial — `BigDecimal.valueOf(serial).stripTrailingZeros().toPlainString()`.
- Заголовки строки 1 совпадают с именами колонок из спеки; листы пишем всегда (пустые — только заголовок).
- `ZipOutputStream` поверх `ByteArrayOutputStream`; `putNextEntry`/`write`/`closeEntry`; `finish()`.

**Тесты (сначала — падают)**. Хелпер `XlsxTestFixtures.unzip(bytes): Map<String,String>`.
1. `write(emptyList, emptyList, emptyList)` → байты начинаются с `PK\x03\x04`.
2. Все 10 записей присутствуют (проверить ключи `unzip`).
3. Транзакция с `amount=500.0`, `date` с мс, `note="обед"`: в `sheet2.xml` есть `обед`,
   `<v>500.0</v>` (или `500`), и serial `ExcelDate.toSerial(date)` присутствует как значение.
4. Экранирование: `note = "a<b&c\"d"` → в XML `a&lt;b&amp;c&quot;d`.
5. Формула не исполняется: `note = "=1+1"` → ячейка с `t="inlineStr"` и текстом `=1+1`
   (в XML нет `<f>` и нет значения вне `<t>`).
6. Число без `.0`-мусора: `colorIndex=2` → `<v>2</v>`.

**Коммит:** `feat: XlsxWriter — минимальный OOXML без зависимостей`

---

## Task 3 — `XlsxReader` (+ round-trip)

**Файлы**
- создать `app/src/main/java/com/example/marle/utils/XlsxReader.kt`
- создать `app/src/test/java/com/example/marle/utils/XlsxReaderTest.kt`

**Интерфейс**
```kotlin
object XlsxReader {
    fun read(bytes: ByteArray): BackupData   // BackupData уже есть в CSVHelper.kt
}
```
Внутренние (видимые тестам):
```kotlin
internal const val MAX_UNZIPPED = 50 * 1024 * 1024
internal fun unzip(bytes: ByteArray, maxBytes: Int = MAX_UNZIPPED): Map<String, ByteArray>
```

**Поведение**
- `unzip`: читает `ZipInputStream`, копит байты; если суммарно превышено `maxBytes` —
  `throw IllegalArgumentException("xlsx too large")` (защита от zip-бомбы).
- XML-парсер: `DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true;
  setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
  setFeature("http://xml.org/sax/features/external-general-entities", false);
  setFeature("http://xml.org/sax/features/external-parameter-entities", false);
  setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true) }`.
  Поиск элементов по local name (namespace main =
  `http://schemas.openxmlformats.org/spreadsheetml/2006/main`).
- Листы: `xl/workbook.xml` → пары (name, r:id); `xl/_rels/workbook.xml.rels` → id→target;
  путь части = `"xl/" + target`. Берём листы с именами Categories/Transactions/Goals.
- `sharedStrings.xml` (часть может отсутствовать): каждый `<si>` → конкатенация всех `<t>`.
- Заголовок — первая `<row>`; карта `colLetter` → имя колонки (без учёта регистра).
- Строки данных: для каждого `<c>` берём `r` (→ буквы колонки), `t` и значение:
  `t="s"` → индекс в sharedStrings; `t="inlineStr"`/`t="str"` → текст из `<is><t>`/`<v>`;
  иначе `<v>` как число. Ячейку сопоставляем полю по заголовку; неизвестные колонки игнорируем.
- `date`: числовая ячейка → `ExcelDate.fromSerial`; строковая → три формата
  (`dd.MM.yyyy HH:mm:ss.SSS`, `…ss`, `dd.MM.yyyy HH:mm`) через `ZoneId.systemDefault()`.
- `amount`/`targetAmount`/`initialAmount`: `toDoubleOrNull` после `replace(',', '.')`.
  `colorIndex`: `toIntOrNull() ?: 0`. Пустые/битые строки → в `errors` и пропуск;
  строки без обязательных полей (для tx: date и amount) — тоже в `errors`.
- Если ни одного из трёх листов нет → `throw IllegalArgumentException("Not a marle backup file")`.

**Тесты (сначала — падают)**
1. **Round-trip**: списки с unicode, `note` c `;`, `"`, `\n`, `=SUM(A1)`, датой с мс →
   `XlsxWriter.write` → `XlsxReader.read` → поля совпадают (сравнивать по значимым полям, `id` не важен).
2. Пустые списки → пустой `BackupData`, без исключения.
3. **sharedStrings реального Excel**: в фикстуре собрать `sharedStrings.xml` + `sheet2.xml` с
   `t="s"` → текст и число читаются.
4. **Перестановка колонок**: заголовки `note;category;amount;date;type` → значения всё равно
   разложены правильно.
5. **Число, введённое как текст**: `amount` в ячейке `t="inlineStr"` `"1234,56"` → `1234.56`.
6. Битая дата в одной строке → `errors.size == 1`, валидная строка остаётся.
7. Файл без знакомых листов → `IllegalArgumentException`.
8. **XXE/DOCTYPE**: `xl/sharedStrings.xml` с `<!DOCTYPE … <!ENTITY xxe SYSTEM "file:///etc/passwd">>`
   и `&xxe;` → `read` бросает исключение (DOCTYPE запрещён), утечки нет.
9. **Размер**: `unzip(bytes, maxBytes = 16)` на небольшом валидном xlsx → `IllegalArgumentException`.

**Коммит:** `feat: XlsxReader — импорт xlsx с защитой от XXE и бомб`

---

## Task 4 — `XlsxHelper` + ViewModel + экран + строки

**Файлы**
- создать `app/src/main/java/com/example/marle/utils/XlsxHelper.kt`
- изменить `app/src/main/java/com/example/marle/viewmodels/BackupViewModel.kt`
- изменить `app/src/main/java/com/example/marle/screens/BackupScreen.kt`
- изменить `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml`
- изменить `app/src/test/java/com/example/marle/viewmodels/BackupViewModelTest.kt`

**`XlsxHelper`**
```kotlin
object XlsxHelper {
    fun exportToXlsx(
        context: Context, categories: List<Category>,
        transactions: List<Transaction>, goals: List<Goal> = emptyList()
    ): String?
    fun importFromXlsx(inputStream: InputStream): BackupData
}
```
- `exportToXlsx` — копия структуры `CSVHelper.saveToMediaStore`/`saveToDownloadsOld`, но:
  имя `backup_<System.currentTimeMillis()>.xlsx`, MIME
  `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, запись
  `outputStream.use { it.write(XlsxWriter.write(...)) }`; возврат имени или `null`.
- `importFromXlsx` — `XlsxReader.read(inputStream.readBytes())`.

**`BackupViewModel`**
- рядом с `_isExportingCSV`: `_isExportingXLSX`/`isExportingXLSX`; `fun exportXLSX()` —
  копия `exportCSV()`, но `XlsxHelper.exportToXlsx(...)`.
- в `detectAndParse`, сразу после проверки размера, добавить **до** `String(bytes)`:
  ```kotlin
  if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
      return XlsxHelper.importFromXlsx(bytes.inputStream())
  }
  ```
  Импорт `com.example.marle.utils.XlsxHelper`.

**`BackupScreen`**
- `private enum class PendingExport { CSV, JSON, XLSX }`; ветка в `runExport`.
- `val isExportingXLSX by backupViewModel.isExportingXLSX.collectAsStateWithLifecycle()`.
- третья кнопка между CSV и JSON: `onExportXLSX = { requestExport(PendingExport.XLSX) }`,
  текст `R.string.settings_export_xlsx`, `isLoading = isExportingXLSX`.
- во **все** `enabled`-условия добавить `&& !isExportingXLSX` (и у CSV, и у JSON, и у Import).
- `BackupScreenContent` получает `isExportingXLSX: Boolean`, `onExportXLSX: () -> Unit`; обновить `@Preview`.

**Строки** (в оба файла, в блок экспорта рядом с `settings_export_csv`):
- ru: `<string name="settings_export_xlsx">Экспорт Excel (.xlsx)</string>`
- en: `<string name="settings_export_xlsx">Export Excel (.xlsx)</string>`

**`BackupViewModelTest`**
- в `setup`: `mockkObject(XlsxHelper)`; в `tearDown`: `unmockkObject(XlsxHelper)`.
- `exportXLSX sets isExportingXLSX true then false`:
  `every { XlsxHelper.exportToXlsx(any(), any(), any(), any()) } returns "backup.xlsx"`.
- `importFile detects xlsx by PK magic`:
  `every { XlsxHelper.importFromXlsx(any()) } returns BackupData(transactions = listOf(testTransaction))`;
  `contentResolver.openInputStream` → `ByteArrayInputStream(byteArrayOf(0x50, 0x4B, 0x03, 0x04))`;
  `importFile(uri, RESTORE)` → `coVerify { restoreRepository.replaceAll(...) }`.
- проверить, что существующие тесты (невалидные байты → JSON) не задеты.

**Коммит:** `feat: экспорт .xlsx и автоопределение формата на импорте`

---

## Task 5 — CSV: нейтрализация формул (12.29)

**Файлы**
- изменить `app/src/main/java/com/example/marle/utils/CSVHelper.kt`
- изменить `app/src/test/java/com/example/marle/utils/CSVHelperImportTest.kt`

**Изменения**
- `private fun csvEscape` → `internal fun csvEscape`; в начале: если `value` непустой и
  `value[0] in "=+-@"` и значение не начинается с `'`, вернуть `"'$escaped"` (сначала префикс,
  потом обычное экранирование; проще — префикс `'` к уже экранированному результату).
- добавь `internal fun unescapeFormula(s: String): String`:
  если `s.length > 1 && s[0] == '\'' && s[1] in "=+-@"` → вернуть `s.substring(1)`, иначе `s`.
- применить `unescapeFormula` в `finishField()` к значению перед `result.add(...)`.
- `private fun writeContent` → `internal fun writeContent` (для round-trip теста).

**Тесты**
1. `csvEscape("=1+1") == "'=1+1"`, `csvEscape("@x")`, `csvEscape("-x")`, `csvEscape("+x")` — с `'`.
2. `csvEscape("обычный текст")` без изменений; `csvEscape("a;b")` → `"a;b"` (кавычки как раньше).
3. Round-trip: `Transaction(note = "=SUM(A1)")`, `writeContent(StringWriter, …)` → `importFromCSV` →
   `note == "=SUM(A1)"` (импорт снял `'`).
4. Импорт `'=x` без кавычек → поле `=x`; `'привет` → остаётся `'привет` (не трогаем).

**Коммит:** `fix: нейтрализация формул в CSV (12.29)`

---

## Task 6 — CSV: запись с переводом строки внутри кавычек (12.28)

**Файлы**
- изменить `app/src/main/java/com/example/marle/utils/CSVHelper.kt`
- изменить `app/src/test/java/com/example/marle/utils/CSVHelperImportTest.kt`

**Изменения**
- добавить `internal fun readCsvRecords(reader: java.io.BufferedReader): List<String>`:
  посимвольное чтение, `inQuotes` (удвоенная `""` внутри кавычек — литерал), конец записи по `\n`
  **вне** кавычек; у каждой записи убрать хвостовой `\r`.
- в `importFromCSV` заменить `val lines = reader.readLines()` на
  `val records = readCsvRecords(reader)` и итерировать `records` (остальная логика та же:
  BOM, `trim()`, распознавание маркеров, `parseCsvRow`).

**Тесты**
1. Заметка в кавычках с переводом строки:
   `17.07.2026 12:00;EXPENSE;Еда;100.00;"первая\nвторая"` → `note == "первая\nвторая"`.
2. Запись с `\r\n` внутри кавычек не ломает разбор (минимум — нет лишних `errors`).
3. Существующие тесты CSV зелёные (регресс).

**Коммит:** `fix: многострочные поля в CSV при импорте (12.28)`

---

## Review Focus — failure modes, у каждого есть тест

1. **Excel пишет sharedStrings, а не inline** → Task 3 тест 3.
2. **Пользователь переставил колонки в Excel** → Task 3 тест 4 (сопоставление по заголовку).
3. **Текст вида `=1+1` не должен стать формулой** → Task 2 тест 5 и round-trip Task 3 тест 1.
4. **XXE/DOCTYPE в подсунутом xlsx** → Task 3 тест 8 (DOCTYPE запрещён).
5. **Zip-бомба / распаковка больше лимита** → Task 3 тест 9 (`unzip(bytes, maxBytes=16)`).
6. **Дата с миллисекундами и локальной зоной не теряется** → Task 1 тест 3, Task 3 тест 1.

## Definition of Done

- [ ] Task 1–6 реализованы, каждый со своим коммитом.
- [ ] `./gradlew testDebugUnitTest` — все зелёные (новых тестов ~25).
- [ ] `./gradlew assembleDebug` собирается.
- [ ] `docs/history.md` — запись об изменении; `docs/backlog.md` — 12.28/12.29 закрыты.
- [ ] Ручная проверка: экспорт `.xlsx` из приложения, открыть в LibreOffice/Sheets (видно 3 листа,
      дата — настоящая дата), сохранить, импортировать обратно — данные совпадают.
- [ ] CSV-файл с заметкой `=SUM(A1)` открывается в Excel без вычислений; импорт возвращает исходный текст.

## Открытые вопросы к владельцу

Этот план не трогает: JSON-бэкап, конвертацию валют, схему БД. Если нужно что-то из этого — отдельная задача.