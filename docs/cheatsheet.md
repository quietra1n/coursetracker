# Шпаргалка для защиты CourseTracker

Короткая памятка. Полный протокол с командами и ожидаемыми ответами — в `docs/checks.md`,
архитектура C4 — в `docs/c4.md`.

## За 30 секунд

> Это учебный трекер курсов. Три отдельных Spring Boot JVM общаются по HTTP:
> `gateway :8080 → catalog :8081 → provider :8082`. Браузер заходит только на nginx `:80`.
> Доказательство — `GET /api/topology`: ответ вложенный, значит запрос реально прошёл
> через три сервиса. База PostgreSQL есть только у gateway, миграции применяет one-shot
> контейнер `migrate` (`Exited (0)` — это успех). Один fat jar запускается тремя точками
> входа через `PropertiesLauncher`.

## Цифры, которые надо помнить

| Что | Значение |
|---|---|
| JVM-процессов | 3 (gateway, catalog, provider) |
| Контейнеров в compose | 6 (db, migrate, provider, catalog, gateway, nginx) |
| Публичный порт | 80 (nginx); 8080/8081/8082 — только для проверок |
| Максимум курсов в ответе | 10 |
| Кэш catalog | TTL 12 мин, до 200 записей, метрики `pt.cache.*` |
| Цепь provider | 3 ошибки → 60 с → 1 пробный запрос, метрики `pt.source.*` |
| Оценка подбора | 0–10 + `scoreExplanation` |
| Юнит-тесты | 20 зелёных |
| Демо-логин | `demo@example.com / demopass123` |

## Команды, которые показываем

```powershell
docker compose ps -a
curl.exe http://localhost/actuator/health
curl.exe http://localhost:8081/actuator/health
curl.exe http://localhost:8082/actuator/health
```

```powershell
$login = '{"email":"demo@example.com","password":"demopass123"}' |
  curl.exe -s -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '@-'
$token = ($login | ConvertFrom-Json).access_token
curl.exe http://localhost/api/topology -H "Authorization: Bearer $token"
```

```powershell
bash tools/smoke.sh
powershell -ExecutionPolicy Bypass -File .\tools\demo-run.ps1
git log -1 --format=%H
```

## Вопросы и быстрые ответы

**Почему три сервиса, а не один?**
Каждый имеет отдельную ответственность: gateway — UI/JWT/БД, catalog — доменная логика
и кэш, provider — внешние платформы и breaker. Три процесса, три порта, реальные HTTP-вызовы.

**Как доказать, что они общаются?**
`/api/topology` возвращает `{"service":"gateway","catalog":{"service":"catalog","provider":{...}}}`.
Gateway вызывает `catalog:8081/internal/info`, catalog вызывает `provider:8082/internal/info`.
Плюс логи: `docker compose logs catalog --no-color`.

**Почему `migrate` в `Exited (0)`?**
One-shot Flyway: применил `V1__init.sql`, создал таблицы и демо-пользователей, завершился
успешно. `restart: "no"`, gateway ждёт `service_completed_successfully`.

**Где метрики?**
`pt.cache.access/hit/miss/size` — в catalog; `pt.source.requests` и
`pt.source.breaker.open{platform}` — в provider. `/actuator/**` открыт без логина.

**Что будет, если остановить provider?**
`docker compose stop provider` → catalog вернёт понятную JSON-ошибку (502), `/api/topology`
упадёт. После трёх неудач цепь откроется на 60 с, затем один пробный запрос.
`docker compose start provider` — восстановление.

**Почему демо-курсы помечены?**
Stepik/Coursera/Udemy часто отвечают 401/403/429. Provider делает реальный запрос,
фиксирует код и возвращает `[ДЕМО]` с `sourceStatus`. Фильтр `realOnly=true` такие
записи скрывает. Вымысел никогда не выдаётся за данные платформы.

**Почему нет Whitelabel HTML?**
У каждого сервиса свой `@RestControllerAdvice`; код `invalid_request` доходит от catalog
до публичного `/api/**`. nginx не проксирует `/internal/**` — отдаёт 404.

**Как работает тема?**
`localStorage('theme')`, fallback на `prefers-color-scheme`, CSS-переменные,
переход 180 мс, анимации только `transform`/`opacity`, учтён `prefers-reduced-motion`.

## Если растерялся

Скажи: «Покажу топологию и логи internal/info — это подтверждает общение трёх JVM»,
затем открой http://localhost/ui/topology и выполни `bash tools/smoke.sh`.
