# Product Backlog

Статусы: `Done` · `In Progress` · `Testing` · `To Do` · `Backlog`

## Эпик 1. Анализ требований

| ID | Задача | Приоритет | Исполнитель | Статус |
|---|---|---|---|---|
| T-01 | Изучить исходные требования к проекту | High | BA | Done |
| T-02 | Сформировать функциональные требования (FR) | High | BA | Done |
| T-03 | Сформировать нефункциональные требования (NFR) | High | BA | Done |
| T-04 | Написать User Stories | High | BA | Done |
| T-05 | Составить Product Backlog | High | BA | Done |
| T-06 | Согласовать API-контракт Frontend ↔ Backend | High | BA + Backend | Done |

## Эпик 2. Backend

| ID | Задача | Приоритет | Исполнитель | Статус |
|---|---|---|---|---|
| T-10 | Настроить Maven-проект, зависимости | High | Backend | Done |
| T-11 | Реализовать модель домена (Student, Topic, Subject, …) | High | Backend | Done |
| T-12 | Реализовать `ContingentParser` | High | Backend | Done |
| T-13 | Реализовать `ThematicPlanParser` | High | Backend | Done |
| T-14 | Реализовать `ScheduleParser` | High | Backend | Done |
| T-15 | Реализовать `LxpParser` | High | Backend | Done |
| T-16 | Реализовать `JournalGenerator` | High | Backend | Done |
| T-17 | Реализовать `JournalService` (оркестрация) | High | Backend | Done |
| T-18 | Реализовать `CatalogService` (in-memory CRUD) | Medium | Backend | Done |
| T-19 | Реализовать `ReportStore` (хранение отчётов) | Medium | Backend | Done |
| T-20 | REST API: `/api/v1/health` | High | Backend | Done |
| T-21 | REST API: `/api/v1/catalog/subjects` | Medium | Backend | Done |
| T-22 | REST API: `/api/v1/catalog/teachers` | Medium | Backend | Done |
| T-23 | REST API: `/api/v1/reports/generate` | High | Backend | Done |
| T-24 | REST API: `/api/v1/reports/{id}/download` | High | Backend | Done |
| T-25 | Кастомные исключения + глобальный обработчик | Medium | Backend | Done |
| T-26 | Обработка ошибок 400 / 404 / 422 / 500 | High | Backend | Done |

## Эпик 3. Frontend

| ID | Задача | Приоритет | Исполнитель | Статус |
|---|---|---|---|---|
| T-30 | Свёрстать sidebar + навигацию | High | Frontend | Done |
| T-31 | Свёрстать 4 карточки загрузки с drag-and-drop | High | Frontend | Done |
| T-32 | Реализовать fetch к `/reports/generate` | High | Frontend | Done |
| T-33 | Реализовать раздел «Справочники» | Medium | Frontend | Done |
| T-34 | Реализовать health-check в сайдбаре | Low | Frontend | Done |
| T-35 | Тёмная тема (CSS-переменные) | Low | Frontend | Done |
| T-36 | Раздел «О сервисе» | Low | Frontend | Done |

## Эпик 4. Тестирование

| ID | Задача | Приоритет | Исполнитель | Статус |
|---|---|---|---|---|
| T-40 | Unit-тесты `JournalGenerator` | High | QA | Done |
| T-41 | Unit-тесты `ContingentParser` | High | QA | Done |
| T-42 | Unit-тесты `ThematicPlanParser` | High | QA | Done |
| T-43 | Unit-тесты `ScheduleParser` | High | QA | Done |
| T-44 | Unit-тесты `LxpParser` | High | QA | Done |
| T-45 | Unit-тесты `CatalogService` | Medium | QA | Done |
| T-46 | Unit-тесты `JournalService` | Medium | QA | Done |
| T-47 | E2E-сценарии (5 шт.) | High | QA | Done |
| T-48 | Описание фактических результатов E2E | High | QA | Done |

## Эпик 5. Инфраструктура и документация

| ID | Задача | Приоритет | Исполнитель | Статус |
|---|---|---|---|---|
| T-50 | Настроить GitHub Actions CI | High | Backend | Done |
| T-51 | Настроить branch protection + PR | Medium | Backend | Done |
| T-52 | README с запуском и API | High | BA | Done |
| T-53 | `docs/requirements.md` | Medium | BA | Done |
| T-54 | `docs/backlog.md` | Medium | BA | Done |
| T-55 | `docs/e2e-scenarios.md` | Medium | QA | Done |
| T-56 | `docs/architecture.md` | Low | Backend | Done |
| T-57 | Подготовить `samples/` для демонстрации | Low | QA | Done |
| T-58 | Подготовка к защите | High | All | In Progress |