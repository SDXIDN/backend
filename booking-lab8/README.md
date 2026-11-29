# ЛР8 — Spring Boot REST API: Spring Data, Liquibase, MapStruct

Продовження ЛР7: ті самі 5 моделей і REST API, але замість in-memory репозиторіїв — реальна БД PostgreSQL.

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
docker exec -it booking-lab8-db psql -U booking -d booking -c "\dt"
docker exec -it booking-lab8-db psql -U booking -d booking -c "select id, filename from databasechangelog"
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
