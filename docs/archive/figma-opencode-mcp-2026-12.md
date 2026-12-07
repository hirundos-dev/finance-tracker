# Figma MCP — связка Figma ↔ OpenCode

> Архив (2026-12-03). Документ описывает локальный `figma-opencode-mcp` (WS-мост на
> порту 3845), который выведен из конфигурации. Актуальный путь — MCP `figma-console`,
> см. [`docs/design-system/tooling.md`](../design-system/tooling.md).

Способ показывать opencode живые макеты и спецификации компонентов из дизайн-системы
прямо из открытого Figma-файла, без скриншотов и экспорта.

## Что это и как устроено

Локальный MCP-сервер `figma-opencode-mcp` (v0.2.2) поднимает WebSocket-мост на
`ws://localhost:3845`. Figma-плагин, запущенный внутри открытого файла, подключается к мосту
и отдаёт данные по запросам. opencode вызывает сервер по MCP (stdio), сервер — плагин по WS,
плагин — Figma Plugin API.

```
opencode ──MCP stdio──> figma-opencode-mcp (node dist/index.js) ──WS 3845──> Figma-плагин ──> Figma API
```

Ключевые свойства (README инструмента):

- **Без Figma-токена.** В дефолтном режиме нет ни токена, ни Figma REST API.
- **Всё локально.** Данные не покидают машину: сокет биндится на `127.0.0.1`.
- **Работает только с открытым файлом.** Плагин получает доступ к тому, что открыто в
  конкретной сессии Figma (Plugin API-ограничение).

## Состав

| Часть | Путь | Роль |
|---|---|---|
| MCP-сервер | `C:\Users\User\tools\figma-opencode-mcp\dist\index.js` | обрабатывает MCP-вызовы, держит WS-мост |
| Плагин Figma | `...\figma-opencode-mcp\plugin\manifest.json` + `dist/code.js` + `ui.html` | мост клиента; подключение к мосту из открытого файла |
| Мост | `ws://localhost:3845` | канал сервер ↔ плагин |

Оригинал: [github.com/laivannha0202/figma-opencode-mcp](https://github.com/laivannha0202/figma-opencode-mcp).
Локальная копия — отдельный git-репозиторий вне проекта; правки в ней (манифест, ui.html)
не коммитятся в этот проект.

## Запуск

1. **MCP-сервер** стартует вместе с opencode автоматически из конфигурации:
   `"mcp": { "figma": { "type": "local", "command": ["node", "C:/Users/User/tools/figma-opencode-mcp/dist/index.js"], "enabled": true } }`
   в `opencode.json`.
2. **Figma:** открыть нужный файл → **Plugins → Development → Import plugin from manifest** →
   выбрать `plugin/manifest.json` (одноразово) → запустить плагин в файле.
   Плагин коннектится к мосту; строка соединения видна в его ui.
3. **Проверка канала:** попросить opencode вызвать `figma_ping`. Успех — мост живой.

Если opencode не видит инструмент `figma_*` — сервер не поднялся или конфиг не перечитан
(нужен рестарт сессии opencode после правки `opencode.json`).

## Доступные инструменты

| Инструмент | Что делает |
|---|---|
| `figma_ping` | проверить живой ли мост |
| `figma_get_current_page` | текущая страница (имя, id, дети) + `file.pages` и `prototype` (см. ниже) |
| `figma_get_selection` | выделенные узлы (с детьми) |
| `figma_get_node_tree` | дерево узла/страницы глубиной maxDepth |
| `figma_export_selection_json` | выделение как структурированный JSON (геометрия, типографика, цвета, отступы) |
| `figma_audit_selection` | эвристики дизайн-системы (spacing, typography, layout, a11y) |
| `figma_create_frame` | создать фрейм |
| `figma_create_text` | создать текстовый узел |
| `figma_export_image` | выгрузить узел картинкой: по умолчанию — **исходные байты image fill** (полное разрешение, без пере-рендера и обрезки маской), иначе рендер узла (PNG/JPG/SVG, scale); умеет сам писать файл по абсолютному `outputPath` |

Параметры (maxDepth, includeChildren и т.п.) у каждого инструмента свои; точные схемы —
в `...\figma-opencode-mcp\docs\tools.md`.

`figma_export_image` добавлен в локальную копию (в апстриме его нет) — им забираем
реальные ассеты из макета. Адресация узла — `nodeId` или точное имя слоя на текущей
странице, поэтому имена слоёв в макете договариваемся держать по конвенции
(`logo_tbank` и т.п.). Пример: выгрузить `logo_tbank` в
`app/src/main/res/drawable-nodpi/logo_tbank.png`.

По умолчанию каждый вызов сопровождается подтверждением пользователя в opencode
(`"permission": { "mcp_*": "ask" }`).

## Прототипы и анимация: что читается, а что нет

Мост отдаёт данные прототипа, но не «проигрывает» анимацию:

- **Читается:** `node.reactions` — любой узел в ответах `figma_get_selection`,
  `figma_get_node_tree` и `figma_export_selection_json` несёт поле `reactions`
  (trigger → actions → `transition` с `type`, `duration`, `easing`, включая
  cubic-bezier и spring). Инстансы несут `variantProperties` (состояния
  interactive-компонентов). Медиа-заливки несут `scaleMode`, `imageHash`,
  `videoHash`. `figma_get_current_page` дополнительно возвращает `file.pages`
  и `prototype`: `flowStartingPoints`, `prototypeStartNodeId` и
  `nodesWithReactions` — узлы с реакциями по всему файлу (бюджет 200 записей /
  20 000 узлов, при обрезке `scanned.truncated = true`).
- **Читается (эффекты):** `node.effects` — узел несёт свои эффекты как есть:
  `LAYER_BLUR` (`radius`, `blurType`), `BACKGROUND_BLUR`, тени и нативный
  **`GLASS`** (стекло: `radius`, `refraction`, `depth`, `lightAngle`,
  `lightIntensity`, `dispersion`, `splay`). Узел без эффектов поля не несёт
  (пустой массив не отдаётся), `figma.mixed` → строка `"mixed"`.
- **Не читается напрямую:** Figma Motion (таймлайн, ключевые кадры) — в Plugin API
  нет ни `keyframe`, ни `timeline`. Байты видео тоже недоступны (`getVideoByHash`
  в типизации 1.128 нет), виден только факт слоя и `videoHash`.

Важно: после правки плагина Figma держит в памяти старый `plugin/dist/code.js`,
пока плагин не запущен заново (Plugins → Development → …). Без перезапуска новые
поля молча не появятся — это выглядит как «анимации/эффектов в файле нет».

## Figma Motion: как всё-таки читать таймлайн

Plugin API таймлайн не отдаёт, но Figma Motion экспортирует анимацию в SVG/CSS
(«Export to code» / обычный экспорт фрейма в SVG). В таком файле есть всё для
переноса в Compose:

- `@keyframes` послойно: `transform` / `opacity` на 0 % и 100 % (или больше шагов);
- `animation: <name> <duration> <timing> <iteration>` — длительность, кривая, повтор;
- SMIL `<animate>` внутри `<filter>` — например анимация blur через `stdDeviation`;
- `animation-timing-function` как `cubic-bezier(...)` (Material‑кривые `0,0,0.2,1`
  и `0.4,0,1,1`).

Чего экспорт **не** несёт: эффект `GLASS` (refraction/dispersion/splay) — в SVG нет
аналога, блоки выгружаются плоской заливкой. Поэтому «в Figma стекло есть, в SVG
пропало» — ожидаемое поведение формата, а не баг файла; параметры стекла и прочих
эффектов берём только через MCP (`effects`).

Полезные соответствия при переносе: `feGaussianBlur stdDeviation` = Figma
`radius / 2`; углы в экспорте — радианы (`rotate(0.262rad)` = 15.01°).

## Воркфлоу: показать компонент дизайн-системы и перенести в код

1. **Открой файл в Figma** (не URL — именно файл в приложении/браузере с запущенным плагином).
2. **Выдели во Figma** нужный экран/компонент/спецификацию (например, фрейм-«спека» компонента).
3. **Скажи opencode**, например: «Прочитай мой выделенный фрейм через Figma MCP».
   Можно сразу уточнить цель: «имплементируй компонент по спеке» / «сверь текущий
   компонент с макетом» / «расскажи, что в макете».
4. opencode вызовет `figma_get_selection` и/или `figma_export_selection_json` и
   `figma_get_node_tree` — и будет работать по тому, что реально лежит в файле.

Рекомендации:

- Для больших страниц проси `figma_export_selection_json` без лишней глубины
  (уровень детей сверяй `figma_get_node_tree`).
- Спеки компонентов в Figma лежат как отдельные фреймы большого размера; выделение
  такой спеки целиком даёт все тексты ревью и состояния.
- После имплементации полезно вернуться к спеке с вопросом «все ли свойства
  отражены» — так расхождения находятся до ревью кода.

## Типичные проблемы

| Проблема | Причина | Решение |
|---|---|---|
| плагин не импортируется / «must be a valid URL» | `allowedDomains` в `manifest.json` с IP-литералом — валидатор Figma принимает только hostname | `ws://localhost:3845` (не `127.0.0.1`) в `allowedDomains` и в `WS_URL` файла `ui.html` (CSP) |
| opencode не видит `figma_*` | конфиг добавлен в работающую сессию | перезапустить сессию opencode после правки `opencode.json` |
| opencode не видит `figma_export_image` (или новое поле узла) | MCP-сервер поднят со старым `dist`; Figma держит старый `plugin/dist/code.js` | пересобрать (`npm run verify`), затем перезапустить плагин в Figma **и** сессию opencode: плагин берёт новый `code.js` только при повторном запуске, сервер — только при старте opencode |
| `figma_ping` молчит | плагин не запущен в файле или мост не поднялся | запустить плагин в открытом файле; проверить `Get-NetTCPConnection -LocalPort 3845` |
| данные не те | активна другая страница/выделение пустое | выделить нужный узел во Figma и попросить `figma_get_selection` |

## Ссылки

- Инструмент: `C:\Users\User\tools\figma-opencode-mcp\` (README.md, docs/architecture.md)
- Скрины/данные проекта — `docs/archive/audit-2026-09/report-2026-09-09-code-audit.md`, дизайн-спецификации —
  архив процесса (`.superpowers/archive/`, вне git)
- История внедрения компонентов по спекам — `docs/history.md`