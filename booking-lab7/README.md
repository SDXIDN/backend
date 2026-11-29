# ЛР7 — Spring Boot REST API (вступ)

Предметна область: **бронювання кімнат**. Проєкт створено з мінімальним набором компонентів
(`spring-boot-starter-web`, Lombok, тести) — без БД; сховище — in-memory (`ConcurrentHashMap`).

## Моделі (5)
`Venue` (заклад) · `Room` (кімната → venueId) · `Customer` (клієнт) · `Booking` (бронювання → roomId, customerId) · `Review` (відгук → roomId, customerId)

## Структура (package-by-feature)
```
com.course.booking
├── common/     InMemoryRepository, CrudService, винятки, GlobalExceptionHandler
├── venue/      Venue, VenueRepository, VenueService, VenueController
├── room/       …
├── customer/   …
├── booking/    …  (+ BookingStatus)
└── review/     …
```
Розмежування: **Controller** (HTTP) → **Service** (правила предметної області) → **Repository** (зберігання).

## CRUD для кожної моделі
| Метод | Шлях | Результат |
|-------|------|-----------|
| GET | `/api/v1/{ресурс}` | 200, список (фільтри: `venues?city=`, `rooms?venueId=`, `bookings?roomId=&customerId=`, `reviews?roomId=`) |
| GET | `/api/v1/{ресурс}/{id}` | 200 / 404 |
| POST | `/api/v1/{ресурс}` | 201 / 400 / 404 / 409 |
| PUT | `/api/v1/{ресурс}/{id}` | 200 — повна заміна |
| PATCH | `/api/v1/{ресурс}/{id}` | 200 — змінюються лише передані поля |
| DELETE | `/api/v1/{ресурс}/{id}` | 204 / 404 / 409 |

Ресурси: `venues`, `rooms`, `customers`, `bookings`, `reviews`.

## Бізнес-правила
- 400 — порожні/некоректні поля, `endTime ≤ startTime`, рейтинг не в 1–5, некоректний JSON/enum
- 404 — немає сутності або посилання (`venueId`, `roomId`, `customerId`) вказує в нікуди
- 409 — дубль email, перетин бронювань у кімнаті (скасовані не враховуються), видалення сутності, на яку є посилання

## Запуск і приклади
```
mvn spring-boot:run
mvn test
```
```
curl -X POST localhost:8080/api/v1/venues -H 'Content-Type: application/json' \
  -d '{"name":"Main Hall","address":"Shevchenka 1","city":"Chernivtsi"}'
curl -X POST localhost:8080/api/v1/rooms -H 'Content-Type: application/json' \
  -d '{"name":"Room A","capacity":20,"hourlyPrice":250,"venueId":1}'
curl -X PATCH localhost:8080/api/v1/rooms/1 -H 'Content-Type: application/json' -d '{"capacity":30}'
curl -X DELETE localhost:8080/api/v1/rooms/1
```

> Дані зберігаються лише в пам'яті й зникають після перезапуску. У ЛР8 `InMemoryRepository`-класи
> замінюються справжніми JPA-репозиторіями.
