# Протокол показа на защите

Порядок демонстрации: сначала состояние контейнеров, затем доказательство общения сервисов,
потом сценарии и устойчивость. Все команды — из корня проекта (`D:\DevOps`).

## 1. Состояние стека

```powershell
docker compose ps -a
```

Ожидается:

```
db        Up (healthy)
migrate   Exited (0)
provider  Up (healthy)
catalog   Up (healthy)
gateway   Up (healthy)
nginx     Up
```

**Вопрос:** почему `migrate` в `Exited (0)`?
**Ответ:** это one-shot Flyway-контейнер: он применил `V1__init.sql`, создал таблицы
`users`, `course_progress`, `study_goal`, `flyway_schema_history`, засеял демо-пользователей
и корректно завершился. `restart: "no"`; gateway стартует только после
`condition: service_completed_successfully`.

## 2. Health

```powershell
curl.exe http://localhost/actuator/health
curl.exe http://localhost:8081/actuator/health
curl.exe http://localhost:8082/actuator/health
```

Каждый: `{"status":"UP","groups":["liveness","readiness"]}`.
Актуатор открыт без логина: Spring Security осталась только в gateway и разрешает
`/actuator/**`, а в catalog/provider её нет вовсе.

## 3. Доказательство общения трёх сервисов

```powershell
$login = '{"email":"demo@example.com","password":"demopass123"}' |
  curl.exe -s -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '@-'
$token = ($login | ConvertFrom-Json).access_token
curl.exe http://localhost/api/topology -H "Authorization: Bearer $token"
```

Ожидаемый вложенный ответ:

```json
{"service":"gateway","catalog":{"service":"catalog","provider":{"service":"provider","status":"UP"}}}
```

**Вопрос:** почему это доказательство, а не «три контейнера рядом»?
**Ответ:** `/api/topology` в gateway вызывает `CatalogClient` (`RestClient`) →
`GET http://catalog:8081/internal/info`, catalog вызывает `ProviderClient` →
`GET http://provider:8082/internal/info`. Три разных JVM, три разных порта,
реальные HTTP-запросы. В `ProviderClient`/`CatalogClient` есть `@Primary`
удалённый источник, поэтому обращения к платформам тоже идут по сети.

Дополнительно: `docker compose logs catalog --no-color | Select-String internal/info`
показывает входящий запрос; `docker inspect` у каждого контейнера — разные PID/процессы Java.

## 4. Сценарии приложения

```powershell
curl.exe 'http://localhost/api/courses?topic=Java&limit=5' -H "Authorization: Bearer $token"
curl.exe 'http://localhost/api/courses?realOnly=true' -H "Authorization: Bearer $token"
curl.exe -X POST http://localhost/api/recommend -H "Authorization: Bearer $token" `
  -H 'Content-Type: application/json' -d '{"goal":"Java","hoursPerWeek":6}'
curl.exe -X POST http://localhost/api/plan -H "Authorization: Bearer $token" `
  -H 'Content-Type: application/json' -d '{"goal":"Java","weeks":12,"hoursPerWeek":6,"courseCount":3}'
```

- В каталоге — до 10 результатов, ссылки «Открыть» в новой вкладке, бейджи `ДЕМО`/`РЕАЛЬНЫЙ`.
- В подборе — оценка 0–10 и `scoreExplanation` с весами.
- В плане — понедельная таблица, узкие места, альтернативы, прогноз на 3 и 6 месяцев.
- Фильтр «Тема» ищет и в теме, и в названии: `topic=Docker` находит курс с темой `DevOps`.
  Если ничего не найдено, на странице есть ссылка «Сбросить фильтры» и подсказка по значениям.

### Граничный случай (обязательно показать)

```powershell
curl.exe -i -X POST http://localhost/api/plan -H "Authorization: Bearer $token" `
  -H 'Content-Type: application/json' -d '{"goal":"Java","weeks":12,"hoursPerWeek":1,"courseCount":20}'
```

Ожидается `HTTP/1.1 400` и JSON:

```json
{"error":"invalid_request","message":"Невозможно построить план: 1 ч в неделю на 20 курсов..."}
```

Не должно быть `500` и `Whitelabel Error Page`: `IllegalStateException` ловится
`CatalogExceptionHandler`, а `onStatus(...)` в `CatalogClient` переносит в gateway и
`message`, и код `invalid_request`. Это проверяет `tools/smoke.sh`.

## 5. Прогресс и БД

```powershell
curl.exe -X POST http://localhost/api/progress -H "Authorization: Bearer $token" `
  -H 'Content-Type: application/json' -d '{"courseId":"demo-stepik-java","title":"Java","doneModules":3,"totalModules":10,"deadline":"2026-12-31"}'
curl.exe http://localhost/api/progress -H "Authorization: Bearer $token"
```

Процент и статус считает catalog (`ProgressCalculator`), запись сохраняет gateway в PostgreSQL.
Просроченный дедлайн даёт предупреждение «Отстаёте от графика».

## 6. Метрики и устойчивость

```powershell
curl.exe http://localhost:8081/actuator/metrics/pt.cache.access
curl.exe http://localhost:8081/actuator/metrics/pt.cache.hit
curl.exe http://localhost:8082/actuator/metrics/pt.source.requests
curl.exe http://localhost:8082/actuator/metrics/pt.source.breaker.open
```

**Вопрос:** где живут метрики?
**Ответ:** кэш и скоринг — в catalog (`pt.cache.*`, TTL 12 мин, до 200 записей),
запросы к платформам и состояние цепи — в provider (`pt.source.requests`,
`pt.source.breaker.open`). Эндпоинты открыты без логина и проксируются только через
`location /actuator/` nginx; внутренние `/internal/**` наружу не выходят
(nginx отдаёт 404, проверка есть в `tools/smoke.sh`).

**Вопрос:** что будет, если остановить provider?

```powershell
docker compose stop provider
curl.exe -i http://localhost/api/topology -H "Authorization: Bearer $token"
docker compose start provider
```

Catalog вернёт понятную ошибку (502 с сообщением), а не HTML; после 3 неудач цепь
откроется на 60 с, затем будет один пробный запрос. `/api/topology` упадёт,
пока provider недоступен, — это ожидаемо и хорошо видно на защите.

**Вопрос:** почему демо-курсы помечены, а не выдаются за реальные?
**Ответ:** Stepik/Coursera/Udemy иногда отвечают 401/403/429. Provider фиксирует
фактический код, возвращает `[ДЕМО]`-записи и предупреждение
«данные демонстрационные, платформа вернула HTTP 401». Фильтр `realOnly=true`
скрывает их и честно сообщает, что реальных курсов нет. Реальные записи при HTTP 200
парсятся из ответа платформы и помечаются `РЕАЛЬНЫЙ`.

## 7. Полный прогон

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\demo-run.ps1
type artifacts\demo\summary.txt
```

Все запросы должны иметь статус 200, кроме намеренно невыполнимого плана — 400.
HTML/JSON ответы сохраняются в `artifacts/demo/`.

Перед сдачей:

```powershell
mvn -B test          # 19 тестов зелёные
git status --short   # пустой
git log -1 --format=%H
```
