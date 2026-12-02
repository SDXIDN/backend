---
marp: true
theme: default
paginate: true
title: Лабораторна робота №9 — Spring Data (зв'язки, N+1, транзакції)
---

# Лабораторна робота №9
## Spring Boot REST API: Spring Data, частина 2

Проєкт: **booking service** (продовження ЛР8)
Пакет: `com.course.booking`

> Мета: змоделювати зв'язки між сутностями, побачити проблему N+1 і усунути її, керувати транзакціями та безпечно віддавати великі обсяги даних.

---

## Завдання

| # | Вимога |
|---|--------|
| 1 | `spring.jpa.open-in-view=false` |
| 2 | Зв'язки OneToOne, OneToMany/ManyToOne, ManyToMany |
| 3 | Показ SQL Hibernate |
| 4 | Демонстрація N+1 |
| 5 | Власні `@Query` для усунення N+1 |
| 6 | `@Transactional` з `Propagation` |
| 7 | Seed: збільшити обсяг даних |
| 8 | `Pageable` для великих обсягів |

---

## Конфігурація

```properties
spring.jpa.open-in-view=false
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.liquibase.contexts=seed
spring.data.web.pageable.max-page-size=100
```

- `open-in-view=false`: lazy-зв'язки не можна «дочитати» у контролері чи при серіалізації JSON; усе, що потрібно відповіді, читається в сервісі
- `show-sql`: у консолі видно кожен запит, тому N+1 легко помітити

---

## Модель зв'язків

```
customers 1──1 customer_profiles        (@MapsId, спільний PK)

venues 1──* rooms 1──* bookings *──1 customers
                 1──* reviews  *──1 customers
rooms  *──* amenities                   (room_amenities)
```

Нові таблиці (Liquibase 006-008): `customer_profiles`, `amenities`, `room_amenities`, `booking_attempts`.

---

## OneToOne: профіль клієнта

```java
@Entity @Table(name = "customer_profiles")
public class CustomerProfileEntity {
    @Id private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "customer_id")
    private CustomerEntity customer;
    ...
}
```

- PK профілю = PK клієнта, додатковий індекс не потрібен
- Зворотний `@OneToOne` на `CustomerEntity` **навмисно відсутній**: inverse-сторона OneToOne завжди завантажується жадібно і дала б ще один N+1

---

## OneToMany / ManyToOne та ManyToMany

```java
// VenueEntity
@OneToMany(mappedBy = "venue")
private Set<RoomEntity> rooms = new LinkedHashSet<>();

// RoomEntity
@ManyToMany
@JoinTable(name = "room_amenities",
    joinColumns = @JoinColumn(name = "room_id"),
    inverseJoinColumns = @JoinColumn(name = "amenity_id"))
private Set<AmenityEntity> amenities = new LinkedHashSet<>();
```

- Власник OneToMany — сторона `@ManyToOne` (там FK)
- `Set` замість `List` у ManyToMany: менше зайвих операцій з таблицею зв'язку
- Усе LAZY, без `cascade`

---

## Проблема N+1

`GET /api/v1/demo/n-plus-one/venues`

```
select ... from venues                      -- 1 запит
select ... from rooms where venue_id=?      -- для закладу №1
select ... from rooms where venue_id=?      -- для закладу №2
...                                         -- N запитів
```

Для N закладів: **1 + N** запитів. На seed (50 закладів) — 51.

Для бронювань гірше: кожне бронювання тягне ще `room`, `room.venue`, `customer` → до **1 + 3N**.

---

## Виправлення: власні `@Query`

```java
@Query("""
    select distinct v from VenueEntity v
    left join fetch v.rooms order by v.id""")
List<VenueEntity> findAllWithRooms();

@Query(value = """
    select b from BookingEntity b
    join fetch b.room r join fetch r.venue join fetch b.customer""",
    countQuery = "select count(b) from BookingEntity b")
Page<BookingEntity> findPageWithDetails(Pageable pageable);
```

Результат: **1 запит** для закладів, **select + count** для сторінки бронювань.

---

## Доказ: статистика Hibernate (тест)

```java
statistics.clear();
demoService.venuesNaive();
assertThat(statistics.getPrepareStatementCount()).isEqualTo(1 + venues);

statistics.clear();
venueService.findAllWithRooms();
assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
```

`NPlusOneTest` рахує реальні SQL-запити, а не покладається на «на око» з консолі.

---

## Пастка: join fetch колекції + Pageable

`join fetch r.amenities` разом з `Pageable` змушує Hibernate **пагінувати в пам'яті** (читати всю таблицю, попередження HHH90003004).

Рішення для `GET /api/v1/rooms/page` у два кроки:

1. `select r.id from RoomEntity r` — сторінка id у SQL
2. `join fetch` venue та amenities лише `where r.id in :ids`

Для ToOne-зв'язків (бронювання) fetch join з пагінацією безпечний.

---

## @Transactional і Propagation

| Метод | Propagation | Навіщо |
|-------|-------------|--------|
| `BookingService.create` | `REQUIRED` | одна транзакція на операцію |
| `recordSuccess` | `MANDATORY` | журнал успіху лише разом з бронюванням |
| `recordFailure` | `REQUIRES_NEW` | запис про помилку переживає rollback |
| `findPage` (журнал) | `SUPPORTS` | читання з транзакцією чи без |

Виклики йдуть між **різними біанами** (через проксі); self-invocation ігнорує `@Transactional`.

---

## Сценарій захисту: журнал спроб

1. `POST /bookings` — успіх → у `booking_attempts` рядок `SUCCESS`
2. Те саме з перетином часу → **409**, бронювання немає
3. `GET /booking-attempts` → рядок `FAILED` **є**, попри rollback
4. Виклик `recordSuccess` без транзакції → `IllegalTransactionStateException`

Тест: `TransactionPropagationTest` (клас не транзакційний, щоб бачити реальні межі).

---

## Seed: великий обсяг даних

Liquibase changeSet-и 009 (PostgreSQL) і 010 (H2), контекст `seed`:

| Таблиця | Рядків |
|---------|--------|
| venues | 50 |
| rooms | 500 |
| customers | 2 000 |
| bookings | 50 000 |
| reviews | 5 000 |

Дані детерміновані, бронювання в одній кімнаті не перетинаються. У тестах контекст `test` — БД порожня.

---

## Pageable

`GET /api/v1/bookings/page?page=0&size=20&sort=startTime,desc`

```json
{ "content": [...], "page": 0, "size": 20,
  "totalElements": 50000, "totalPages": 2500, "hasNext": true }
```

- ліміт розміру сторінки 100 (`max-page-size`), тому `size=100000` не вичитає всю таблицю
- сортування лише за дозволеними полями, інакше 400
- окремий `countQuery` без join fetch
- стабільний JSON-контракт замість серіалізації `PageImpl`

---

## Висновки

- LAZY за замовчуванням + `open-in-view=false` змушує працювати з даними усвідомлено
- N+1 видно за SQL у консолі і доводиться статистикою Hibernate
- Рішення: `join fetch` для потрібного графа, два кроки для колекцій з пагінацією
- `Propagation` дозволяє точно вказати, що має відкотитись разом з операцією, а що ні
- Seed і `Pageable` показують, що API витримує великий обсяг даних
