# Архитектура

## Слои
┌──────────────────────────────────────────────┐
│ Frontend (SPA, vanilla JS) │
│ index.html · styles.css · app.js │
└──────────────────┬───────────────────────────┘
│ fetch (JSON, multipart)
┌──────────────────▼───────────────────────────┐
│ API (Javalin) │
│ HealthController · CatalogController · │
│ ReportController │
└──────────────────┬───────────────────────────┘
│ вызовы методов
┌──────────────────▼───────────────────────────┐
│ Service │
│ JournalService · CatalogService · │
│ ReportStore │
└──────┬───────────────────────────────┬───────┘
│ │
┌──────▼──────────────┐ ┌───────▼────────┐
│ parser/ │ │ excel/ │
│ ContingentParser │ │ JournalGen- │
│ ThematicPlanParser │ │ erator │
│ ScheduleParser │ └───────┬────────┘
│ LxpParser │ │
└──────┬──────────────┘ │
│ │
┌──────▼───────────────────────────────▼────────┐
│ model/ (POJO) │
│ Student · Topic · Subject · ScheduleEntry · │
│ CurriculumEntry · LxpRow · CatalogSubject · │
│ CatalogTeacher │
└───────────────────────────────────────────────┘

text

## Поток данных: генерация журнала
Пользователь
│ 4 файла + group (multipart)
▼
POST /api/v1/reports/generate
│
▼
ReportController.generate
│
▼
JournalService.generate
├─ ContingentParser → List<Student>
├─ ContingentParser.extractGroup → String (группа)
├─ ThematicPlanParser → List<Subject> (темы)
├─ ScheduleParser → List<CurriculumEntry> + List<ScheduleEntry>
├─ LxpParser → List<LxpRow>
├─ Фильтр LXP по ФГОС-группе
├─ normalize: алиасы «Английский язык» → «Иностранный язык», «Физ-ра» → «Физическая культура»
▼
JournalGenerator.generate
 ├─ Лист «Ж <дисциплина>» — шапка R2/R5/R7/R9/R10, 22 даты, Итоговая оценка
 └─ Лист «<дисциплина>» — R4/R6/R8, даты + темы + часы, Всего, Подпись
▼
byte[] xlsx
│
▼
ReportStore.put(id, bytes)
│
▼
{ reportId, downloadUrl }
│
▼
GET /api/v1/reports/{id}/download → .xlsx

text

## Обработка ошибок

| Исключение | HTTP-статус | Где бросается |
|---|---|---|
| `FileFormatException` | 400 | `ReportController` при неполной/неверной загрузке |
| `ParseException` | 422 | Парсеры при некорректном содержимом |
| `ReportNotFoundException` | 404 | `ReportController.download` |
| `Exception` (fallback) | 500 | `GlobalExceptionHandler` |

## Пакеты

| Пакет | Ответственность |
|---|---|
| `api` | HTTP-слой, валидация, формирование ответов |
| `service` | Оркестрация бизнес-логики |
| `service.parser` | Чтение `.docx`/`.xlsx` в доменные модели |
| `service.excel` | Запись итогового `.xlsx` |
| `model` | Доменные сущности (POJO) |
| `exception` | Кастомные исключения и глобальный обработчик |