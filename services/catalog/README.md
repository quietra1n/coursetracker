# catalog (:8081)

Доменный центр CourseTracker: каталог, план, скоринг, рекомендации, прогресс и кэш.

## Ответственность

- `GET /internal/courses` — фильтрация (тема, уровень, платформа, бюджет, язык, сертификат, `realOnly`), до 10 результатов;
- `POST /internal/plan` — понедельный план, узкие места, альтернативы, прогноз 3/6 месяцев;
- `POST /internal/recommend` — оценка 0–10 и `scoreExplanation` с весами;
- `POST /internal/progress` — процент, статус и предупреждение об отставании;
- `GET /internal/info` — вложенный ответ для `/api/topology`;
- `ResponseCache`: TTL 12 мин, до 200 записей, нормализация ключа;
- метрики Micrometer `pt.cache.access`, `pt.cache.hit`, `pt.cache.miss`, `pt.cache.size`.

## Вызовы

`ProviderClient` — реальный `RestClient` по адресу `PROVIDER_URL=http://provider:8082`.
`RemoteCourseSource` в provider — `@Primary`; источники не подменяются локальным методом.

## Что никогда не делает

Не имеет базы данных и внешних HTTP-клиентов платформ. Spring Security,
`DataSourceAutoConfiguration` и `HibernateJpaAutoConfiguration` исключены: внутренние
ответы остаются JSON, а не HTML-редиректом.

Точка входа: `com.example.coursetracker.catalog.CatalogApplication`.
