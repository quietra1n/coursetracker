# CourseTracker — трекер учебных курсов

Учебный проект: **три микросервиса в docker-compose, которые реально общаются между собой**,
с описанной архитектурой (C4) и протоколом защиты.

```
браузер → nginx :80 → gateway :8080 → catalog :8081 → provider :8082 → Stepik / Coursera / Udemy
                          │
                          └── PostgreSQL 16 (только gateway)
```

Доказательство общения — один запрос `GET /api/topology`, который проходит через три
отдельных JVM-процесса:

```json
{"service":"gateway","catalog":{"service":"catalog","provider":{"service":"provider","status":"UP"}}}
```

## Стек

Java 17, Spring Boot 3.5, Maven, Docker + docker compose, PostgreSQL 16, nginx,
Thymeleaf, Flyway, Micrometer, JWT (HS256), Git/GitHub. Node.js, Python, React и CDN не используются.

## Быстрый запуск

```powershell
cd D:\DevOps
copy .env.example .env   # при первом запуске; замените JWT_SECRET и POSTGRES_PASSWORD
notepad .env             # при необходимости
docker compose build
docker compose up -d
docker compose ps -a
```

Ожидаемое состояние:

- `db`, `provider`, `catalog`, `gateway`, `nginx` — `Up (healthy)`;
- `migrate` — `Exited (0)` (это успешное завершение one-shot Flyway, не ошибка).

Данные не теряются при `docker compose down`. **Не используйте `docker compose down -v`**,
если нужно сохранить БД.

### Логины (регистрация закрыта)

| Email | Пароль |
|---|---|
| `demo@example.com` | `demopass123` |
| `student@example.com` | `qwerty123` |

Пользователи создаются миграцией `V1__init.sql`. Пароли хранятся как BCrypt.

### Порты

| Адрес | Что это |
|---|---|
| `http://localhost/` | nginx — единственная публичная точка, UI и `/api/**` |
| `http://localhost:8080/` | gateway напрямую (для проверок) |
| `http://localhost:8081/` | catalog (только для проверок: health, метрики) |
| `http://localhost:8082/` | provider (только для проверок: health, метрики) |

`/internal/**` **не проксируется nginx** и доступен только внутри сети `appnet`.

## Основные эндпоинты

### gateway (публичные)

| Метод | Путь | Назначение |
|---|---|---|
| POST | `/api/auth/login` | JWT + httpOnly-cookie `access_token` |
| GET | `/api/courses` | каталог с фильтрами `topic`, `level`, `platform`, `maxPrice`, `language`, `certificate`, `realOnly`, `limit≤10` |
| POST | `/api/plan` | понедельный план (невыполнимый → `400` с JSON-сообщением) |
| POST | `/api/recommend` | подбор курса с оценкой 0–10 и объяснением |
| GET | `/api/topology` | gateway → catalog → provider (три JVM) |
| GET/POST | `/api/progress` | прогресс из PostgreSQL / сохранение прогресса |
| GET | `/actuator/health`, `/actuator/metrics/**` | без логина |

### catalog (внутренние)

`/internal/courses`, `/internal/plan`, `/internal/recommend`, `/internal/progress`, `/internal/info`.

### provider (внутренние)

`/internal/courses` (нормализованные данные платформ), `/internal/info`.

## Проверка после запуска

```powershell
docker compose ps -a
curl.exe http://localhost/actuator/health
curl.exe http://localhost:8081/actuator/health
curl.exe http://localhost:8082/actuator/health
```

Каждый health: `{"status":"UP","groups":["liveness","readiness"]}`.

Логин и топология (PowerShell 5.1 плохо цитирует JSON, поэтому используем stdin):

```powershell
$login = '{"email":"demo@example.com","password":"demopass123"}' |
  curl.exe -s -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '@-'
$token = ($login | ConvertFrom-Json).access_token
curl.exe http://localhost/api/topology -H "Authorization: Bearer $token"
```

Полный сценарий проверок:

```powershell
# сохранит HTML/JSON, topology, health, метрики в artifacts/demo и summary.txt
powershell -ExecutionPolicy Bypass -File .\tools\demo-run.ps1
```

В CI (Linux/macOS/Git Bash):

```bash
bash tools/smoke.sh
```

Метрики без логина:

```powershell
curl.exe http://localhost:8081/actuator/metrics/pt.cache.access
curl.exe http://localhost:8082/actuator/metrics/pt.source.requests
curl.exe http://localhost:8082/actuator/metrics/pt.source.breaker.open
```

## Тесты

```powershell
# если Maven установлен
mvn -B test
# если Maven не установлен
docker run --rm -v "${PWD}:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B -ntp test
```

20 юнит-тестов: ключи кэша, TTL/LRU, скоринг, построение плана, проверка невыполнимого плана,
дедлайны, JWT, breaker, честность демо-данных, вложенная топология.

## Структура

```
pom.xml                   один fat jar (PropertiesLauncher)
Dockerfile                сборка образа из одного jar
docker-compose.yml        db, migrate, provider, catalog, gateway, nginx
nginx/conf.d/default.conf публичные маршруты, без /internal/**
src/main/resources/
  db/migration/V1__init.sql  Flyway: users, course_progress, study_goal + демо-пользователи
  application-*.yml          профили gateway/catalog/provider
  templates/, static/        Thymeleaf UI и тема
src/main/java/com/example/coursetracker/
  gateway/  UI, JWT, JPA, фасад /api/**, CatalogClient
  catalog/  домен: каталог, план, скоринг, кэш, прогресс; ProviderClient
  provider/ реальные запросы к платформам, нормализация, breaker
  common/   DTO и контракт CourseSource
docs/c4.md, docs/checks.md, docs/cheatsheet.md  архитектура, протокол и шпаргалка защиты
tools/smoke.sh, tools/demo-run.ps1
light-site/index.html     статическая демо-страница, открывается без сборки
.github/workflows/ci.yml  mvn test → compose build/up → smoke
```

## Честность данных

Платформы часто блокируют запросы (401/403/429). Provider делает реальный HTTP-запрос,
при ошибке включает `SourceBreaker` (3 ошибки → 60 с → пробный запрос) и возвращает
**только явно помеченные** `[ДЕМО]` записи с предупреждением об исходном коде ответа.
Фильтр `realOnly=true` скрывает демо и сообщает, что реальных курсов нет.
Цены и даты вымышленных курсов никогда не выдаются за данные платформ.

## Публикация

Репозиторий создан локально. После добавления remote:

```powershell
git remote add origin https://github.com/<вас>/<репозиторий>.git
git branch -M main
git push -u origin main
```
