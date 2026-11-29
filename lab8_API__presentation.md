# Лабораторна робота №8 — Spring Data (Liquibase, JPA, MapStruct)

Продовження ЛР7: той самий REST API «бронювання кімнат», але замість in-memory репозиторіїв — PostgreSQL, схему якої версіонує Liquibase.

## Моделі (домен «бронювання кімнат»)

| Entity | Таблиця | Зв'язки |
|--------|---------|---------|
| `VenueEntity` | `venues` | 1 — N `rooms` |
| `RoomEntity` | `rooms` | N — 1 `venues` (`venue_id`) |
| `CustomerEntity` | `customers` | `email` унікальний |
| `BookingEntity` | `bookings` | N — 1 `rooms`, N — 1 `customers`, статус `PENDING` / `CONFIRMED` / `CANCELLED` |
| `ReviewEntity` | `reviews` | N — 1 `rooms`, N — 1 `customers`, `rating` 1–5 |

Зв'язки `@ManyToOne(fetch = LAZY)`. У відповідях API вони спрощені до `venueId`, `roomId`, `customerId`.

## Схема БД (Liquibase)

`db/changelog/db.changelog-master.yaml` підключає п'ять файлів: `001-create-venues` … `005-create-reviews`.

- Зовнішні ключі: `fk_rooms_venue`, `fk_bookings_room`, `fk_bookings_customer`, `fk_reviews_room`, `fk_reviews_customer`.
- `UNIQUE(customers.email)`.
- `CHECK`: `capacity >= 1`, `hourly_price > 0`, `end_time > start_time`, `rating BETWEEN 1 AND 5`.
- Індекси на зовнішніх ключах і на `venues.city`.
- Застосовані changeSet повторно не виконуються (історія в `databasechangelog`).
- `spring.jpa.hibernate.ddl-auto: validate`: Hibernate таблиці не створює, а лише перевіряє збіг сутностей зі схемою.

## Шари (package-by-feature)

```
com.course.booking
 ├─ common/     винятки, ApiError, GlobalExceptionHandler
 ├─ venue/      VenueEntity, VenueRepository, VenueService, VenueController, DTO, VenueMapper
 ├─ room/       … + RoomStatsRepository (JdbcTemplate), RoomStatsDto
 ├─ customer/   … + CustomerMapper (вручну)
 ├─ booking/    … + BookingStatus
 └─ review/     …
```

Controller приймає запит і повертає DTO, Service містить правила та `@Transactional`, Repository працює з БД.

## Репозиторії

- `JpaRepository` + derived-методи: `findByCityIgnoreCase`, `findByVenueId`, `findByRoomId`, `findByCustomerId`, `findByRoomIdAndCustomerId`, `existsByEmailIgnoreCase…`.
- `BookingRepository.existsOverlapping`: JPQL-запит перетину інтервалів (`start < :end and end > :start`), що ігнорує `CANCELLED` і саме бронювання під час PUT/PATCH.
- `RoomStatsRepository`: **`JdbcTemplate`** з SQL-агрегацією (`left join` + `avg` + `count` + `having`), ендпоінт `GET /api/v1/rooms/stats?minReviews=`.

## DTO і маппінг

Для кожної сутності три типи: `XxxRequest` (POST/PUT, з валідацією), `XxxPatchRequest` (PATCH, поля необов'язкові), `XxxDto` (відповідь).

| Сутність | Маппінг |
|----------|---------|
| `Venue`, `Room`, `Booking`, `Review` | **MapStruct** (`@Mapper(componentModel = "spring")`) |
| `Customer` | **вручну** (`CustomerMapper`, звичайний `@Component`) |

- PATCH у MapStruct: `nullValuePropertyMappingStrategy = IGNORE`, у ручному маппері перевірка на `null`.
- Зв'язки (`room`, `customer`, `venue`) мапер ігнорує, їх виставляє сервіс після завантаження сутності з БД.

## Валідація

`@Valid` на кожному `@RequestBody`. Анотації в `*Request` / `*PatchRequest`:

| Анотація | Де |
|----------|----|
| `@NotNull` | `roomId`, `customerId`, `venueId`, `startTime`, `endTime`, `rating`, `capacity`, `hourlyPrice` |
| `@NotBlank` | `name`, `address`, `city` |
| `@NotEmpty` | `fullName`, `email` |
| `@Size` | довжини рядків, `comment` до 1000 |
| `@Min` / `@Max` | `capacity` 1–1000, `rating` 1–5 |
| `@DecimalMin` / `@Digits` | `hourlyPrice` > 0, до 2 знаків після коми |
| `@Email` / `@Pattern` | `email`, `phone` (7–15 цифр, необов'язковий `+`) |

## Правила та коди помилок

| Код | Коли |
|-----|------|
| 400 | помилка валідації (у `message` перелік полів), зламаний JSON, невідомий enum, некоректний `id` у шляху, `endTime` не пізніше `startTime` |
| 404 | сутності немає або посилання (`venueId`, `roomId`, `customerId`) вказує в нікуди |
| 409 | дубль email, перетин бронювань у кімнаті, видалення закладу з кімнатами, кімнати чи клієнта з бронюваннями або відгуками, порушення обмежень БД |

Відповідь про помилку: `{status, error, message, timestamp}`. Статус нового бронювання за замовчуванням `PENDING`.

## Конфігурація

- `application.properties`: PostgreSQL `localhost:5433`, БД/користувач/пароль `booking`, `open-in-view=false`.
- `application-h2.properties`: профіль `h2` для запуску без Docker і для тестів (`ddl-auto: none`, схему створює Liquibase).
- `compose.yaml`: контейнер `booking-lab8-db` (PostgreSQL 16, порт 5433 → 5432).
- У `main` задано `TimeZone.setDefault(UTC)`: PostgreSQL відхиляє застарілий ідентифікатор `Europe/Kiev` зі стандартного часового поясу системи.

## Тести

- `ApiFlowTest`: наскрізний CRUD через `MockMvc`, помилки 400 / 404 / 409, звіт `rooms/stats`, формат повідомлень валідації.
- `RepositoriesTest`: `@DataJpaTest`, derived-запити, JPQL-запит перетину, зв'язки.
- `MappersTest`: MapStruct і ручний маппер, семантика PATCH.
- `DtoValidationTest`: анотації валідації на всіх `Request`.

Тести йдуть на H2 (профіль `h2`) з тими самими міграціями Liquibase, Docker не потрібен.

Запуск: `mvn clean test` (з папки `booking-lab8`).

## Перевірка роботи

1. `docker compose up -d`, потім `mvn spring-boot:run`.
2. У БД: `docker exec -it booking-lab8-db psql -U booking -d booking -c "\dt"`: 5 таблиць і `databasechangelog`, `databasechangeloglock`.
3. Створіть заклад, кімнату, клієнта, бронювання, відгук (приклади в `README.md`).
4. Перезапустіть застосунок: дані збереглись у БД (на відміну від ЛР7).
5. `POST /api/v1/venues` з порожніми полями дає `400`, друге бронювання на той самий час дає `409`.
6. `GET /api/v1/rooms/stats?minReviews=1` повертає середній рейтинг кімнат (JdbcTemplate).
