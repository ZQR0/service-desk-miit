# REST API MVP

Base path: `/api/v1`. API использует Spring Security session cookie и CSRF. Время передаётся в ISO 8601 с offset. Мутации принимают DTO с `@Valid`; JPA-сущности наружу не возвращаются.

## Аутентификация

1. `GET /api/v1/auth/csrf` — получить CSRF token и cookie.
2. `POST /login` как `application/x-www-form-urlencoded`: `username`, `password`, `_csrf`.
3. Сохранять session cookie.
4. Для POST/PATCH/PUT/DELETE передавать cookie-токен в `X-XSRF-TOKEN`.
5. `GET /api/v1/auth/me` — текущие `id`, `login`, `role`, `departmentId`.
6. `POST /logout` с CSRF — завершить сессию.

Анонимный API-запрос получает JSON `401`, недостаточная роль — JSON `403`. Browser routes перенаправляют анонимного пользователя на `/login`.

## Ошибки и страницы

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Request validation failed",
  "fieldErrors": {"description": "must not be blank"},
  "timestamp": "2026-12-01T10:00:00Z"
}
```

- `400` — параметры, JSON или validation;
- `401` — нет/истекла аутентификация;
- `403` — недостаточно прав;
- `404` — объект отсутствует или скрыт ролевой областью;
- `409` — конфликт или бизнес-правило.

Пагинация: `page` с нуля, `size` 1–100, разрешённые поля `sort` задаются каждым endpoint. Ответ содержит `content`, `page`, `size`, `totalElements`, `totalPages`.

## Реализованные endpoints

### Users и references

| Method | Path | Доступ |
| --- | --- | --- |
| GET/POST | `/api/v1/users` | `ADMIN` |
| GET/PATCH | `/api/v1/users/{id}` | `ADMIN` |
| PUT | `/api/v1/users/{id}/password` | `ADMIN` |
| GET | `/api/v1/users/me` | authenticated |
| PUT | `/api/v1/users/me/password` | authenticated |
| GET | `/api/v1/departments` | authenticated |
| GET | `/api/v1/roles` | authenticated |

Пароли и password hash никогда не входят в response DTO. Для `TEACHER`, `DEPARTMENT_HEAD`, `DEPARTMENT_STAFF` обязателен `departmentId`; последнего администратора нельзя понизить.

### Catalog и audiences

| Method | Path | Доступ |
| --- | --- | --- |
| GET | `/api/v1/catalog`, `/api/v1/catalog/{id}` | authenticated |
| POST/PATCH/DELETE | `/api/v1/catalog...` | `ADMIN` |
| GET | `/api/v1/audiences`, `/api/v1/audiences/{id}` | authenticated |
| POST/PATCH/DELETE | `/api/v1/audiences...` | `ADMIN` |

Обычный пользователь видит только active-записи. DELETE выполняет мягкую деактивацию.

### Requests

| Method | Path | Описание |
| --- | --- | --- |
| GET | `/api/v1/requests` | список в области текущей роли |
| POST | `/api/v1/requests` | создать от имени CurrentUser |
| GET | `/api/v1/requests/{id}` | видимые детали |
| GET | `/api/v1/requests/{id}/history` | история видимой заявки |

Создание принимает только идентификаторы справочников и опциональное описание до 4000 символов:

```json
{
  "audienceId": 12,
  "serviceId": 5,
  "description": "Не включается проектор"
}
```

Автор, статус и время определяются сервером. Начальный статус — `PENDING_HEAD`; одновременно создаётся первая запись истории, а due date вычисляется из snapshot срока услуги. Недоступная пользователю заявка возвращается как `404`.

## Не входит в MVP

Endpoints workflow actions, dashboard, notifications и checklists не публикуются до реализации соответствующих бизнес-сервисов.
