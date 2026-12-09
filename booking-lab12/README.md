# ЛР12 — Reporting: FreeMarker, openhtmltopdf, CSV

Продовження ЛР11. Нижче опис ЛР12, далі ЛР11, ЛР10 і ЛР9.

# ЛР11 — Auditing, Envers, Spring Batch

Продовження ЛР10. Нижче опис ЛР11, далі ЛР10 і ЛР9.

# ЛР10 — Spring Boot REST API: Swagger / OpenAPI

Продовження ЛР9: бізнес-логіка не змінювалась, лише додано документацію (springdoc-openapi). Опис ЛР9 — нижче.

# ЛР9 — Spring Boot REST API: Spring Data (зв'язки, N+1, транзакції, пагінація)

Продовження ЛР8 (той самий проєкт): додано зв'язки між сутностями, демонстрацію й виправлення N+1, Propagation, великий seed і Pageable.
Технічні відомості про запуск БД і базовий CRUD — нижче (без змін відносно ЛР8).

Вимоги: JDK 21, Maven 3.9+, Docker (для PostgreSQL).

## Запуск з PostgreSQL

1. Запустити базу даних (з папки проєкту):
```
docker compose up -d
```
2. Запустити застосунок:
```
mvn spring-boot:run
```
Liquibase автоматично створить таблиці. Сервер: http://localhost:8080

3. Зупинити застосунок: `Ctrl + C`. Зупинити базу: `docker compose down` (дані зберігаються у volume, повне очищення: `docker compose down -v`).

PostgreSQL слухає порт **5433** (щоб не конфліктувати з іншими проєктами), БД `booking`, користувач `booking`, пароль `booking`.

## Запуск без Docker (H2 в пам'яті)

PowerShell:
```
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```
Git Bash / Linux / macOS:
```
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Схему так само створює Liquibase, але дані зникають після зупинки.

## Тести

```
mvn clean test
```
Docker не потрібен: тести працюють на H2 (профіль `h2`) з тими самими Liquibase-міграціями.

## Перевірка БД (PostgreSQL)

```
docker exec -it booking-lab12-db psql -U booking -d booking -c "\dt"
docker exec -it booking-lab12-db psql -U booking -d booking -c "select id, filename from databasechangelog"
```

## API

Ресурси: `venues`, `rooms`, `customers`, `bookings`, `reviews` (`/api/v1/{ресурс}`): GET, GET /{id}, POST, PUT /{id}, PATCH /{id}, DELETE /{id}.

Додатково: `GET /api/v1/rooms/stats?minReviews=` — звіт середнього рейтингу кімнат (JdbcTemplate).

Приклади:
```
curl -X POST localhost:8080/api/v1/venues -H "Content-Type: application/json" -d '{"name":"Main Hall","address":"Shevchenka 1","city":"Chernivtsi"}'
curl -X POST localhost:8080/api/v1/rooms -H "Content-Type: application/json" -d '{"name":"Room A","capacity":20,"hourlyPrice":250,"venueId":1}'
curl -X POST localhost:8080/api/v1/customers -H "Content-Type: application/json" -d '{"fullName":"Ivan Petrenko","email":"ivan@example.com","phone":"+380501234567"}'
curl -X POST localhost:8080/api/v1/bookings -H "Content-Type: application/json" -d '{"roomId":1,"customerId":1,"startTime":"2026-12-01T10:00:00","endTime":"2026-12-01T12:00:00"}'
curl -X POST localhost:8080/api/v1/reviews -H "Content-Type: application/json" -d '{"roomId":1,"customerId":1,"rating":5,"comment":"Great"}'
curl "localhost:8080/api/v1/rooms/stats?minReviews=1"
curl -X PATCH localhost:8080/api/v1/rooms/1 -H "Content-Type: application/json" -d '{"capacity":30}'
```
У Windows PowerShell зручніше використовувати Postman, бо `curl` там є псевдонімом іншої команди.

Коди помилок: 400 (валідація), 404 (немає сутності або посилання), 409 (дубль email, перетин бронювань, видалення сутності із залежностями).

---

# ЛР9: що додано

| # | Вимога | Де реалізовано |
|---|--------|----------------|
| 1 | `spring.jpa.open-in-view=false` | `application.properties` |
| 2 | OneToOne, OneToMany/ManyToOne, ManyToMany | див. нижче |
| 3 | SQL Hibernate у консолі | `spring.jpa.show-sql=true`, `format_sql=true` |
| 4 | Демонстрація N+1 | `GET /api/v1/demo/n-plus-one/venues`, `/bookings`; тест `NPlusOneTest` |
| 5 | Власні `@Query` проти N+1 | `VenueRepository#findAllWithRooms`, `BookingRepository#findPageWithDetails`, `RoomRepository#findByIdWithDetails` та ін. |
| 6 | `@Transactional` + `Propagation` | `BookingAttemptService` (MANDATORY, REQUIRES_NEW, SUPPORTS), `BookingService#create` (REQUIRED) |
| 7 | Seed великого обсягу | Liquibase `009`/`010` (контекст `seed`) |
| 8 | Pageable | `GET /api/v1/bookings/page`, `/rooms/page`, `/booking-attempts` |

## Зв'язки

| Тип | Сутності | Деталі |
|-----|----------|--------|
| OneToOne | `CustomerEntity` — `CustomerProfileEntity` | спільний PK (`@MapsId`), таблиця `customer_profiles`; ендпоінти `/customers/{id}/profile` |
| OneToMany / ManyToOne | `VenueEntity` 1—* `RoomEntity`; `RoomEntity` 1—* `BookingEntity`, `ReviewEntity` | власник зв'язку — сторона ManyToOne (`@JoinColumn`), зворотна — `mappedBy` |
| ManyToMany | `RoomEntity` *—* `AmenityEntity` | таблиця `room_amenities`, `PUT /rooms/{id}/amenities` |

Усі зв'язки LAZY, без `cascade`: видалення з перевірками лишилось у сервісах (409).

## Запуск seed (PostgreSQL)

Контекст `seed` увімкнено за замовчуванням у `application.properties`. На порожній БД: 50 закладів, 500 кімнат, 2000 клієнтів, 50 000 бронювань, 5 000 відгуків.
Якщо БД уже була створена раніше без seed, але міграції 001-008 застосовані, достатньо просто запустити застосунок: Liquibase виконає лише нові changeSet-и 009/010.
Повторити з нуля: `docker compose down -v && docker compose up -d`.

H2 (за замовчуванням порожня, щоб тести були швидкими):
```
mvn spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments=--spring.liquibase.contexts=seed
```

## Демонстрація N+1 (для захисту)

1. Запустити застосунок з seed, відкрити консоль.
2. Проблема: `curl localhost:8080/api/v1/demo/n-plus-one/venues` — у консолі один `select ... from venues`, а потім **окремий** `select ... from rooms where venue_id=?` для кожного закладу (1 + N).
3. Виправлення: `curl localhost:8080/api/v1/venues/details` — один `select ... from venues left join rooms`.
4. Те саме для бронювань: `GET /api/v1/demo/n-plus-one/bookings?size=20` (запити на rooms, venues, customers по одному) проти `GET /api/v1/bookings/page?size=20` (один запит з трьома join + count).
5. Точні числа підтверджує `mvn test -Dtest=NPlusOneTest` (статистика Hibernate: venues = 1+N проти 1).

## Propagation (для захисту)

- Успішне бронювання → запис `SUCCESS` у `booking_attempts` **в тій самій транзакції** (`MANDATORY`).
- Бронювання з перетином → 409 і rollback, але запис `FAILED` **залишається** (`REQUIRES_NEW`): `GET /api/v1/booking-attempts`.
- `recordSuccess` без транзакції → `IllegalTransactionStateException` (тест `TransactionPropagationTest`).

## Pageable

`GET /api/v1/bookings/page?page=0&size=20&sort=startTime,desc` → `{content, page, size, totalElements, totalPages, hasNext}`.
Розмір сторінки обмежено 100; сортувати можна лише за `id, startTime, endTime, status` (інакше 400).
`GET /api/v1/rooms/page` вибирає сторінку в два кроки (спершу id, потім `join fetch` колекції), щоб Hibernate не пагінував у пам'яті.

## Нові ендпоінти

`GET|PUT|DELETE /customers/{id}/profile`, `GET|POST /amenities`, `DELETE /amenities/{id}`, `GET /rooms/{id}/details`, `PUT /rooms/{id}/amenities`, `GET /rooms/page`, `GET /venues/details`, `GET /bookings/page`, `GET /booking-attempts`, `GET /demo/n-plus-one/venues|bookings`.

---

# ЛР10: Swagger / OpenAPI

Swagger UI: http://localhost:8080/swagger-ui.html — специфікація JSON: http://localhost:8080/v3/api-docs

| # | Вимога | Де реалізовано |
|---|--------|----------------|
| 1 | Документація без змін бізнес-логіки | змінено лише анотації; сервіси, репозиторії, сутності не чіпались |
| 2 | `@Tag` на контролері, `@Operation` з summary і description | усі 9 контролерів |
| 3 | `@ApiResponses`: коди HTTP і опис відповіді | кожен ендпоінт: успішний код (`useReturnTypeSchema`) + 400/404/409 там, де вони можливі |
| 4 | DTO через `@Schema` | усі `*Dto`, `*Request`, `*PatchRequest`, `PageResponse`, `ApiError`, enum-и |
| 5 | `@Entity` відсутні в документації | контролери повертають лише DTO; перевіряє `OpenApiDocsTest` |
| 6 | Помилки задокументовані | `ApiError` як тіло 400/404/409 у `@ApiResponse(content = ...)` |
| 7 | Загальні метадані | `config/OpenApiConfig` (`@OpenAPIDefinition`: назва, опис, версія, автор, ліцензія) |
| 8 | Сховати URL сервера | `servers = @Server(url = "/")` + `config/SwaggerCustomCssController` (CSS ховає блок Servers) |

**Перед здачею замініть** у `OpenApiConfig` ім'я, e-mail і GitHub-посилання автора на свої.

`Pageable` у `/page`-ендпоінтах позначено `@ParameterObject`, тому Swagger показує окремі поля page, size, sort.

Тест: `mvn test -Dtest=OpenApiDocsTest` перевіряє метадані, відносний server, summary/description/responses у кожної операції, схему `ApiError` та відсутність `*Entity` у схемах.

---

# ЛР11: Auditing

Демо-користувачі (HTTP Basic): `admin` / `admin` (роль ADMIN), `user` / `user` (роль USER). Решта API відкрита, `/api/v1/admin/**` лише для ADMIN.

| # | Вимога | Де реалізовано |
|---|--------|----------------|
| 1 | audit fields у трьох сутностях | `audit/AuditableEntity`, сутності Customer, Room, Booking; міграція `011` |
| 2 | користувач із SecurityContext | `audit/CurrentUser`, `audit/SecurityAuditorAware` |
| 3 | користувача немає | `Optional.empty()`, у `created_by`/`updated_by` NULL, збереження не падає |
| 4 | Envers: версія, автор, час | `audit/AuditRevisionEntity` (`revinfo`), `*_aud`, міграція `012` |
| 4.1 | `@NotAudited` | поле `updatedAt`: дублює час ревізії і змінюється при кожному збереженні |
| 5 | ендпоінт історії для ADMIN | `GET /api/v1/admin/history/{customers\|rooms\|bookings}/{id}` |
| 6–8 | chunk-імпорт, processor, skip | пакет `importer`: reader, `CustomerImportProcessor`, `ImportSkipListener`, `app.import.*` |
| 9 | власний identity імпорту | `ImportIdentityListener` (користувач `batch-import`) |
| 10 | 202 + статус | `POST /api/v1/admin/imports/customers?fileName=`, `GET /api/v1/admin/imports/{id}` |
| 11 | повтор файлу = 409 | параметри job: ім'я + SHA-256; `force=true` для свідомого запуску |
| 12 | path traversal | `ImportFileResolver` (білий список, normalize, toRealPath) |
| 13 | схема міграціями | `011`-`013`; `spring.batch.jdbc.initialize-schema=never` |

## Запуск імпорту

Файли лежать у теці `import-data/` (налаштовується `app.import.directory`). Приклад `customers.csv` містить і коректні, і некоректні рядки.
```
curl.exe -u admin:admin -X POST "http://localhost:8080/api/v1/admin/imports/customers?fileName=customers.csv"
curl.exe -u admin:admin http://localhost:8080/api/v1/admin/imports/1
curl.exe -u admin:admin http://localhost:8080/api/v1/admin/history/customers/1
```
Некоректні рядки видно в консолі застосунку: `Import skip: line=4 reason=...`.
Повторний запуск того ж файлу дає 409; `&force=true` запускає знову.

## Тести ЛР11

`mvn test -Dtest=AuditingApiTest,CustomerImportTest`

Примітка: рядки, додані seed-міграціями чистим SQL, у `*_aud` не потрапляють (Hibernate їх не бачить); історія з'являється з першої зміни через API.

---

# ЛР12: Reporting

| # | Вимога | Де реалізовано |
|---|--------|----------------|
| 1 | FreeMarker + openhtmltopdf, перевірка версії | `pom.xml`: `io.github.openhtmltopdf:openhtmltopdf-pdfbox` **1.1.65** (остання на Maven Central на момент роботи, PDFBox 3), `org.freemarker:freemarker` керує Spring Boot |
| 2 | шаблон документа, стилі окремо через `#include` | `templates/pdf/booking-document.ftlh` (шапка, таблиця рядків, підсумок), `templates/pdf/styles.ftlh` |
| 3 | шаблон отримує DTO; дати, зона, знижки, підсумки в Java | `BookingDocumentModel`, `BookingDocumentFactory`, `BookingPricing`, `Formats` |
| 4 | кирилиця: вбудований шрифт і перевірка на старті | `fonts/DejaVuSans*.ttf`, `PdfFonts` (fail-fast), `PdfRenderer` (`useFont`, subset) |
| 5 | адмін PDF зі сторінками, шапкою таблиці на кожній сторінці, ліміт | `bookings-report.ftlh` (`@page`, `counter(page)`, `thead`), `ReportService`, `app.report.max-rows` -> 422 |
| 6 | помилка шаблону/рендерингу = помилка, а не файл | `RETHROW_HANDLER`, збірка PDF у пам'яті, `ReportGenerationException` -> 500 JSON |
| 7 | другий документ зберігається для ідемпотентності | рахунок: таблиця `generated_documents` (міграція 014), унікальний ключ (тип, id бронювання) |
| 8 | після перезапуску повертається збережений | `BookingDocumentService#invoice`, заголовок `X-Document-Source: STORED` |

Додатково (за user story адміністратора): `GET /api/v1/admin/reports/bookings.csv`, потоковий CSV без ліміту (курсор БД, UTF-8 з BOM, захист від CSV injection).

## Ендпоінти

| Запит | Хто | Результат |
|-------|-----|-----------|
| `GET /api/v1/bookings/{id}/confirmation.pdf` | клієнт | підтвердження бронювання (щоразу генерується) |
| `GET /api/v1/bookings/{id}/invoice.pdf` | клієнт | рахунок: перший раз `GENERATED`, далі `STORED` |
| `GET /api/v1/admin/reports/bookings.pdf?from=&to=` | ADMIN | PDF-звіт; дати за UTC, обидва кінці включно |
| `GET /api/v1/admin/reports/bookings.csv?from=&to=` | ADMIN | CSV |

## Перевірка вручну

```
# 1) підтвердження (PDF відкриється в браузері)
http://localhost:8080/api/v1/bookings/1/confirmation.pdf

# 2) рахунок: перший запит
curl.exe -D - -o invoice1.pdf http://localhost:8080/api/v1/bookings/1/invoice.pdf
#    у заголовках: X-Document-Source: GENERATED, X-Document-Sha256: ...

# 3) ПЕРЕЗАПУСТІТЬ застосунок (Ctrl+C, mvn spring-boot:run), другий запит
curl.exe -D - -o invoice2.pdf http://localhost:8080/api/v1/bookings/1/invoice.pdf
#    X-Document-Source: STORED, той самий X-Document-Sha256, файли однакові:
certutil -hashfile invoice1.pdf SHA256
certutil -hashfile invoice2.pdf SHA256

# 4) адмін-звіт: усе (на seed більше 2000 рядків) дає 422 з поясненням
curl.exe -u admin:admin "http://localhost:8080/api/v1/admin/reports/bookings.pdf"
#    вузький період: PDF з номерами сторінок
curl.exe -u admin:admin -o report.pdf "http://localhost:8080/api/v1/admin/reports/bookings.pdf?from=2026-01-02&to=2026-01-02"

# 5) CSV
curl.exe -u admin:admin -o bookings.csv "http://localhost:8080/api/v1/admin/reports/bookings.csv?from=2026-01-02&to=2026-01-02"
```

Рахунок містить дату видачі, тому доказ "не згенеровано знову" простий: після перезапуску дата й хеш лишаються тими самими. Для порожньої БД спершу створіть бронювання (`POST /api/v1/bookings`) або запустіть із seed.

## Тести ЛР12

`mvn test -Dtest='com.course.booking.report.*Test'`

Примітка про шрифт: DejaVu Sans (вільна ліцензія, текст у `fonts/LICENSE-DejaVu.txt`). Щоб використати інший, змініть `app.report.font-regular` і `font-bold`; застосунок не стартує, якщо шрифту немає або в ньому немає українських літер.
