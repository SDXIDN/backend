---
marp: true
theme: default
paginate: true
title: Лабораторна робота №8 — Spring Data
---

# Лабораторна робота №8
## Spring Boot REST API: Spring Data, Liquibase, MapStruct

Проєкт: **booking service**
Пакет: `com.course.booking`

> Мета: замінити штучні in-memory репозиторії з ЛР7 реальною реляційною БД, версіонувати схему й відокремити API від моделі даних через DTO.

---

## Завдання

| # | Вимога |
|---|--------|
| 1 | Обрати реляційну СУБД |
| 2–3 | Підключити Liquibase, створити схему його засобами |
| 4 | Підключити Spring Data, Hibernate, MapStruct, Validation |
| 5 | Відтворити модель БД сутностями (Entity) |
| 6 | Замінити штучні репозиторії на JPA-репозиторії |
| 7 | Хоча б один метод через JdbcTemplate |
| 8 | Переписати CRUD на нових репозиторіях |
| 9 | DTO та маппінг «вручну» і через MapStruct |
| 10 | Валідація на ендпоінтах: `@Valid`, `@NotNull`, `@NotEmpty` тощо |

---

## Що змінилось відносно ЛР7

| Було (ЛР7) | Стало (ЛР8) |
|------------|-------------|
| `InMemoryRepository` на `ConcurrentHashMap` | `JpaRepository` + PostgreSQL |
| Моделі напряму в запитах і відповідях | `Entity` + `Request` / `PatchRequest` / `Dto` |
| Перевірки полів у сервісі вручну | Анотації Bean Validation + `@Valid` |
| Зв'язки як числові `id` | `@ManyToOne` між сутностями + зовнішні ключі |
| Дані зникають після перезапуску | Дані в БД, схема версіонована Liquibase |

Контролери, маршрути й бізнес-правила (404, 409) лишились тими самими.

---

## Обрана СУБД і компоненти

**PostgreSQL 16** у Docker (`compose.yaml`, порт 5433).

```xml
spring-boot-starter-web
spring-boot-starter-data-jpa     Spring Data JPA + Hibernate
spring-boot-starter-validation   Bean Validation
liquibase-core                   міграції
postgresql                       драйвер
h2                               запуск без Docker і тести
mapstruct + mapstruct-processor  маппінг Entity ↔ DTO
lombok                           getter/setter
```

---

## Конфігурація

```properties
spring.datasource.url=jdbc:postgresql://localhost:5433/booking
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml
```

- `ddl-auto=validate`: Hibernate **не створює** таблиці, а перевіряє, що сутності відповідають схемі Liquibase
- `open-in-view=false`: робота з БД лише всередині сервісів (`@Transactional`)
- Профіль `h2` дозволяє запустити проєкт без Docker

---

## Схема БД

```
venues (id, name, address, city)
   ▲
   │ venue_id
rooms (id, name, capacity, hourly_price, venue_id)
   ▲                    ▲
   │ room_id            │ room_id
bookings (id, room_id, customer_id,     reviews (id, room_id, customer_id,
          start_time, end_time, status)            rating, comment)
   │ customer_id                           │ customer_id
   ▼                                       ▼
customers (id, full_name, email UNIQUE, phone)
```

5 таблиць, 6 зовнішніх ключів, індекси на ключах.

---

## Liquibase

```
db/changelog/
 ├─ db.changelog-master.yaml
 └─ changes/
     ├─ 001-create-venues.yaml
     ├─ 002-create-rooms.yaml
     ├─ 003-create-customers.yaml
     ├─ 004-create-bookings.yaml
     └─ 005-create-reviews.yaml
```

- Кожен changeSet має `id` і `author`; Liquibase веде історію у `databasechangelog`
- Застосовані changeSet повторно не виконуються
- Обмеження на рівні БД: `UNIQUE(email)`, `CHECK(rating BETWEEN 1 AND 5)`, `CHECK(capacity >= 1)`, `CHECK(end_time > start_time)`

---

## Приклад changeSet

```yaml
- createTable:
    tableName: rooms
    columns:
      - column:
          name: hourly_price
          type: NUMERIC(10,2)
          constraints:
            nullable: false
      - column:
          name: venue_id
          type: BIGINT
- addForeignKeyConstraint:
    baseTableName: rooms
    baseColumnNames: venue_id
    constraintName: fk_rooms_venue
    referencedTableName: venues
    referencedColumnNames: id
```

---

## Сутності (Entity)

```java
@Entity
@Table(name = "rooms")
public class RoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hourly_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyPrice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private VenueEntity venue;
}
```

Зв'язки `LAZY`: пов'язані об'єкти не завантажуються, поки не потрібні.

---

## JPA-репозиторії

```java
@Repository
public interface RoomRepository extends JpaRepository<RoomEntity, Long> {

    List<RoomEntity> findByVenueId(Long venueId);

    boolean existsByVenueId(Long venueId);
}
```

Запити генеруються з назв методів (derived queries). Для складної умови використано JPQL:

```java
@Query("""
        select count(b) > 0 from BookingEntity b
        where b.room.id = :roomId and b.status <> :cancelled
          and b.id <> :excludeId
          and b.startTime < :end and b.endTime > :start
        """)
boolean existsOverlapping(...);
```

---

## JdbcTemplate

Звіт «рейтинг кімнат» зручніше написати звичайним SQL з агрегацією.

```java
public List<RoomStatsDto> findStats(int minReviews) {
    return jdbcTemplate.query(STATS_SQL,
            (rs, rowNum) -> new RoomStatsDto(
                    rs.getLong("room_id"),
                    rs.getString("room_name"),
                    rs.getDouble("avg_rating"),
                    rs.getLong("review_count")),
            minReviews);
}
```

Ендпоінт: `GET /api/v1/rooms/stats?minReviews=1`

Відповідь: `[{"roomId":1,"roomName":"Room A","avgRating":4.5,"reviewCount":2}]`

---

## DTO

Для кожної сутності три типи:

| Тип | Призначення |
|-----|-------------|
| `XxxRequest` | тіло POST і PUT, усі обов'язкові поля з валідацією |
| `XxxPatchRequest` | тіло PATCH, поля необов'язкові |
| `XxxDto` | відповідь API |

```java
public record RoomDto(Long id, String name, Integer capacity,
                      BigDecimal hourlyPrice, Long venueId) {
}
```

Зв'язок у відповіді спрощується до `venueId`, ентіті назовні не віддаються.

---

## Маппінг через MapStruct

```java
@Mapper(componentModel = "spring")
public interface RoomMapper {

    @Mapping(source = "venue.id", target = "venueId")
    RoomDto toDto(RoomEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "venue", ignore = true)
    RoomEntity toEntity(RoomRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "venue", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patchEntity(RoomPatchRequest request, @MappingTarget RoomEntity entity);
}
```

Код маппера генерується під час компіляції. `IGNORE` для `null` реалізує семантику PATCH. Так замаплено `Venue`, `Room`, `Booking`, `Review`.

---

## Маппінг «вручну»

```java
@Component
public class CustomerMapper {

    public CustomerDto toDto(CustomerEntity entity) {
        if (entity == null) {
            return null;
        }
        return new CustomerDto(entity.getId(), entity.getFullName(),
                entity.getEmail(), entity.getPhone());
    }

    public void patchEntity(CustomerPatchRequest request, CustomerEntity entity) {
        if (request.fullName() != null) {
            entity.setFullName(request.fullName());
        }
    }
}
```

Для `Customer` маппер написано вручну, щоб показати обидва підходи.

---

## Валідація

```java
public record RoomRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @Min(1) @Max(1000) Integer capacity,
        @NotNull @DecimalMin(value = "0.0", inclusive = false)
        @Digits(integer = 8, fraction = 2) BigDecimal hourlyPrice,
        @NotNull Long venueId) {
}
```

```java
@PostMapping
public RoomDto create(@Valid @RequestBody RoomRequest request) { ... }
```

Використано: `@NotNull`, `@NotBlank`, `@NotEmpty`, `@Size`, `@Min`, `@Max`, `@Email`, `@Pattern`, `@DecimalMin`, `@Digits`.

---

## Обробка помилок

| Код | Коли |
|-----|------|
| 400 | помилка валідації (`MethodArgumentNotValidException`), зламаний JSON, невалідний `id`, `endTime` не пізніше `startTime` |
| 404 | сутності або посилання (`venueId`, `roomId`, `customerId`) не існує |
| 409 | дубль email, перетин бронювань, видалення сутності із залежностями, порушення обмежень БД |

Приклад відповіді 400:
```json
{"status":400,"error":"Bad Request",
 "message":"capacity: must be greater than or equal to 1; hourlyPrice: must be greater than 0.0",
 "timestamp":"2026-11-29T13:00:00Z"}
```

---

## Відповідність вимогам лабораторної

| Вимога | Реалізація |
|--------|-----------|
| 1. СУБД | PostgreSQL 16 (Docker) |
| 2–3. Liquibase, схема | `db/changelog/changes/001…005` |
| 4. Spring Data, Hibernate, MapStruct, Validation | `pom.xml` |
| 5. Entity | `VenueEntity`, `RoomEntity`, `CustomerEntity`, `BookingEntity`, `ReviewEntity` |
| 6. JPA-репозиторії | інтерфейси `JpaRepository` у кожному пакеті |
| 7. JdbcTemplate | `RoomStatsRepository`, `GET /rooms/stats` |
| 8. CRUD на нових репозиторіях | усі сервіси переписано |
| 9. DTO, маппінг вручну і MapStruct | `CustomerMapper` (вручну), решта MapStruct |
| 10. Валідація | `@Valid` + анотації в `*Request` |

---

## Тестування

Тести працюють на H2 (профіль `h2`) з тими самими міграціями Liquibase, Docker не потрібен.

| Клас | Що перевіряє |
|------|--------------|
| `RepositoriesTest` | `@DataJpaTest`: derived-запити, JPQL-запит перетину бронювань |
| `MappersTest` | MapStruct і ручний маппер, семантика PATCH |
| `DtoValidationTest` | анотації валідації на всіх `Request` |
| `ApiFlowTest` | наскрізні сценарії: CRUD, 400/404/409, JdbcTemplate-звіт |

Запуск: `mvn clean test`.

---

## Демонстрація

1. `docker compose up -d`, потім `mvn spring-boot:run`
2. Перевірити міграції:
   ```
   docker exec -it booking-lab8-db psql -U booking -d booking -c "\dt"
   ```
3. Створити заклад, кімнату, клієнта, бронювання (див. `README.md`)
4. Перезапустити застосунок: **дані збереглись** у БД
5. `POST` кімнати з `capacity: 0`: відповідь `400` зі списком полів
6. Перетин бронювань: `409`; видалення закладу з кімнатами: `409`
7. `GET /api/v1/rooms/stats?minReviews=1`: звіт через JdbcTemplate

---

## Висновки

- Штучні репозиторії замінено на **Spring Data JPA** з PostgreSQL, схему версіонує **Liquibase**
- Entity повторюють модель БД, API працює з **DTO**; маппінг показано двома способами: MapStruct і вручну
- Один запит реалізовано через **JdbcTemplate**, складний пошук перетинів через JPQL
- Вхідні дані перевіряє **Bean Validation**, помилки повертаються єдиним форматом
- Контролери й бізнес-правила з ЛР7 збережено, тести працюють без зовнішньої БД

**Дякую за увагу!**
