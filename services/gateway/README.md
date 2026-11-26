# gateway (:8080)

Публичный фасад CourseTracker. Единственный сервис со Spring Security, JWT и PostgreSQL.

## Ответственность

- Thymeleaf-страницы `/login`, `/ui/courses`, `/ui/plan`, `/ui/recommend`, `/ui/progress`, `/ui/topology`;
- публичный фасад `/api/**`: логин, каталог, план, подбор, топология, прогресс;
- JWT HS256 в `access_token` + httpOnly-cookie; TTL из `.env`;
- JPA-сущности `users`, `course_progress`, `study_goal` и доступ к БД только через gateway;
- вызовы catalog через `CatalogClient` (`RestClient`, `CATALOG_URL`);
- понятные JSON-ошибки вместо Whitelabel HTML.

## Что он не делает

Не содержит доменной логики каталога/плана/скоринга и не обращается к внешним платформам.
Не регистрирует пользователей: `/api/auth/register` намеренно отсутствует.

## Зависимости и конфигурация

- `SPRING_PROFILES_ACTIVE=gateway`, `GATEWAY_PORT=8080`;
- `CATALOG_URL=http://catalog:8081`, `SPRING_DATASOURCE_*`, `JWT_SECRET`, `ACCESS_TOKEN_TTL_MINUTES`;
- ждёт `db` (healthy), `migrate` (completed), `catalog` (healthy);
- healthcheck: `GET /actuator/health`.

Точка входа: `com.example.coursetracker.gateway.GatewayApplication`.
