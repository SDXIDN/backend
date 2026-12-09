---
marp: true
theme: default
paginate: true
title: Лабораторна робота №11 — Auditing
---

# Лабораторна робота №11
## Auditing: Spring Data Auditing, Hibernate Envers, Spring Batch

Проєкт: **booking service** (продовження ЛР10)
Пакет: `com.course.booking`

> Мета: знати, хто і коли створив чи змінив ключові дані, бачити історію змін та безпечно завантажувати великі файли, щоб помилка в одному рядку не зупиняла весь імпорт і не створювала дублів.

---

## Завдання

| # | Вимога |
|---|--------|
| 1–3 | Audit-поля через Spring Data Auditing і `AuditorAware`; користувач із `SecurityContext`; сценарій без користувача |
| 4 | Історія через Hibernate Envers; одне поле `@NotAudited` з поясненням |
| 5 | Ендпоінт історії для `ADMIN` |
| 6–8 | Chunk-імпорт CSV (Spring Batch): reader, processor, writer; skip із логуванням |
| 9–11 | Власний identity імпорту; запуск через REST (202) і статус; повтор файлу = 409 |
| 12–13 | Захист від path traversal; схема таблиць міграціями Liquibase |

---

## Архітектура

```
REST (HTTP Basic: admin / user)
   │
   ├─► сервіси ──► JPA ──► AuditingEntityListener ──► created/updated at/by
   │                          │
   │                          └─► Envers ──► revinfo + customers_aud / rooms_aud / bookings_aud
   │
   └─► POST /admin/imports ──► Spring Batch (окремий потік)
            reader (CSV) → processor (правила) → writer (JPA) ─► ті самі audit + Envers,
                                                                 автор = "batch-import"
```

Усі дії проходять через один механізм: автор береться з `SecurityContext`.

---

## 1. Audit-поля (пп.1–2)

Три сутності: `CustomerEntity`, `RoomEntity`, `BookingEntity` успадковують `AuditableEntity`:

```java
@MappedSuperclass @EntityListeners(AuditingEntityListener.class) @Audited
public abstract class AuditableEntity {
    @CreatedDate      private LocalDateTime createdAt;
    @CreatedBy        private String createdBy;
    @LastModifiedDate @NotAudited private LocalDateTime updatedAt;
    @LastModifiedBy   private String updatedBy;
}
```

```java
@Component
public class SecurityAuditorAware implements AuditorAware<String> {
    public Optional<String> getCurrentAuditor() { return CurrentUser.name(); }
}
```

`@EnableJpaAuditing` на головному класі; стовпці додає міграція `011`.

---

## 2. Безпека (HTTP Basic)

| Користувач | Пароль | Роль |
|-----------|--------|------|
| `admin` | `admin` | ADMIN |
| `user` | `user` | USER |

- увесь наявний API лишається відкритим, як у ЛР8–10: запити без користувача теж працюють
- `/api/v1/admin/**` (історія, імпорт) доступний лише ADMIN
- якщо передано коректний `Authorization: Basic`, користувач потрапляє в `SecurityContext`, а звідти в audit

---

## 3. Сценарій «користувача немає» (п.3)

`CurrentUser.name()` повертає `Optional.empty()`, якщо автентифікації немає (анонім, системний код).
Spring Data тоді залишає `created_by` / `updated_by` рівними `NULL`; збереження **не падає**. Стовпці nullable.

**Результат з бази після реальних запитів:**

```
  id  |            email             |  created_by  |  updated_by
------+------------------------------+--------------+--------------
 2001 | olena.shevchenko@example.com | batch-import | batch-import
 2004 | audit.demo@example.com       | user         | user
 2005 | no.user@example.com          |              |
```

- `2004`: створено від `user`
- `2005`: створено без входу, автор порожній
- `2001`: створено імпортом

---

## 4. Hibernate Envers (п.4)

- `@Audited` на трьох сутностях; таблиці `customers_aud`, `rooms_aud`, `bookings_aud`
- власна ревізія `AuditRevisionEntity` (таблиця `revinfo`): **номер, час, автор**
- автор у ревізії береться тим самим `CurrentUser` через `RevisionListener`
- зв'язки на інші сутності: `NOT_AUDITED` (зберігається тільки id), колекції `@NotAudited`

З логів Hibernate видно, що кожна зміна створює запис ревізії та версію сутності:

```
insert into revinfo (revtstmp, username) values (?, ?)
insert into customers_aud (created_at, created_by, email, full_name, phone, revtype, updated_by, id, rev) ...
```

---

## 5. `@NotAudited`: який параметр і чому

**Виключено поле `updatedAt`.**

- воно змінюється при кожному збереженні сутності
- вона дублює час ревізії (`revinfo.revtstmp`), який уже зберігається
- у кожній версії воно давало б лише шум і займало місце

**Перевірка в PostgreSQL:** у `customers_aud` є `created_by`, `updated_by`, але **немає** `updated_at`:

```
 id | rev | revtype | full_name | email | phone | created_at | created_by | updated_by
```

---

## 6. Ендпоінт історії для ADMIN (п.5)

`GET /api/v1/admin/history/{customers|rooms|bookings}/{id}`

Формат відповіді (кожна версія: номер ревізії, час, автор, тип, стан):

```json
[ { "revision": 7, "revisionTime": "2026-12-09T11:40:44", "revisionAuthor": "user",
    "revisionType": "ADD", "snapshot": { "fullName": "Audit Demo", ... } },
  { "revision": 8, "revisionAuthor": "admin",
    "revisionType": "MOD", "snapshot": { "fullName": "Audit Demo Changed", ... } } ]
```

Доступ: без входу **401**, роль USER **403**, невідомий id без історії **404**.
Реалізація: `AuditReader.createQuery().forRevisionsOfEntity(...)`.

---

## 7. Spring Batch: chunk-імпорт (пп.6–8)

`importCustomersJob` → `importCustomersStep`: **reader → processor → writer**

- **reader**: `FlatFileItemReader`; `CustomerLineMapper` запам'ятовує номер рядка
- **processor** (`CustomerImportProcessor`):
  - перевіряє правила (ті самі обмеження, що в REST) та дублікати e-mail у файлі
  - новий клієнт → створює; наявний → оновлює; без змін → `null` (**filter**)
- **writer**: `RepositoryItemWriter` (`save`)
- розмір чанка та ліміт skip з конфігурації: `app.import.chunk-size`, `app.import.skip-limit`
- `faultTolerant()` + `skip(InvalidRowException, FlatFileParseException)`

---

## 8. Вхідний файл і skip із логуванням

`import-data/customers.csv`:

```
fullName,email,phone
Olena Shevchenko,olena.shevchenko@example.com,+380501234567      <- рядок 2
Ivan Petrenko,ivan.petrenko@example.com,                         <- рядок 3
Maria Koval,maria.koval@example.com,+380671112233                <- рядок 4
Broken Row Without Email,not-an-email,+380501111111              <- рядок 5
just-one-column                                                  <- рядок 6
Ivan Duplicate,ivan.petrenko@example.com,+380502222222           <- рядок 7
```

Лог застосунку (кожен skip: **номер рядка і причина**):

```
Import skip: line=5 reason="email неправильно сформована email адреса" email="not-an-email"
Import skip: line=7 reason="duplicate e-mail in file (first seen on line 3)" email="ivan.petrenko@example.com"
Import skip: line=6 reason="Incorrect number of tokens found in record: expected 3 actual 1" input="just-one-column"
```

---

## 9. Запуск через REST: 202 і статус (п.10)

```
POST /api/v1/admin/imports/customers?fileName=customers.csv   -> 202 Accepted
Location: /api/v1/admin/imports/1
{"executionId":1,"status":"STARTING","statusUrl":"/api/v1/admin/imports/1"}
```

```
GET /api/v1/admin/imports/1
{"executionId":1,"status":"COMPLETED","exitCode":"COMPLETED",
 "startTime":"2026-12-09T11:40:12.250303","endTime":"2026-12-09T11:40:12.494164",
 "read":5,"write":3,"filter":0,"skip":3}
```

Job виконується в окремому потоці (`TaskExecutorJobLauncher` + `SimpleAsyncTaskExecutor`), тому запит одразу повертає 202. Лічильники: прочитано 5, записано 3 нових, пропущено 3 рядки.

---

## 10. Власний identity імпорту (п.9)

```java
public void beforeJob(JobExecution e) {
    context.setAuthentication(new UsernamePasswordAuthenticationToken(
        "batch-import", null, List.of(new SimpleGrantedAuthority("ROLE_BATCH"))));
    SecurityContextHolder.setContext(context);
}
```

Job працює в окремому потоці з порожнім `SecurityContext`. Listener підставляє системного користувача `batch-import`, а не адміністратора, який натиснув кнопку.

**Підтвердження в БД:** клієнт `olena.shevchenko@example.com` має `created_by = batch-import`, `updated_by = batch-import`. Те саме видно в автору ревізії Envers.

---

## 11. Повтор файлу: 409 і `force` (п.11)

Ідентифікуючі параметри job: **ім'я файлу + SHA-256 вмісту**. Завершений `JobInstance` із тими самими параметрами Spring Batch не запускає.

```
POST ...?fileName=customers.csv            -> 409
{"status":409,"error":"Conflict",
 "message":"File 'customers.csv' was already imported; use force=true to run it again"}

POST ...?fileName=customers.csv&force=true -> 202   (додається унікальний runId)
```

Другий запуск (id 2): `read 5, write 0, filter 3, skip 3`: три коректні клієнти вже в базі й **не змінились**, тому processor їх відфільтрував, а дублів не створено.

---

## 12. Захист від path traversal (п.12)

`ImportFileResolver`, три рівні:

1. **білий список імені**: `^[A-Za-z0-9][A-Za-z0-9._-]{0,99}\.csv$` (без слешів та `..`)
2. `normalize()` + перевірка, що шлях лишається всередині `app.import.directory`
3. `toRealPath()`: символічне посилання не виводить за межі теки

Результати перевірки:

| Запит | Відповідь |
|-------|-----------|
| `fileName=../x.csv` | **400** `Invalid file name: use only letters, digits, '.', '_' and '-' ...` |
| `fileName=missing.csv` | **404** `Import file not found: missing.csv` |
| без входу | **401** |
| роль `user` | **403** |

---

## 13. Схема лише міграціями Liquibase (п.13)

| Міграція | Що створює |
|----------|-----------|
| `011` | audit-стовпці `created_at/by`, `updated_at/by` у customers, rooms, bookings |
| `012` | `revinfo` та `customers_aud`, `rooms_aud`, `bookings_aud` |
| `013` | таблиці та послідовності Spring Batch (`BATCH_*`) |

- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate лише перевіряє схему
- `spring.batch.jdbc.initialize-schema=never`: Spring Batch нічого не створює сам

Старт на чистій PostgreSQL: `Run: 12, Filtered out: 1 (DBMS mismatch: seed для H2)`, **Update has been successful**. Таблиця `batch_job_execution` після двох запусків:

```
 job_execution_id |  status   | exit_code
                1 | COMPLETED | COMPLETED
                2 | COMPLETED | COMPLETED
```

---

## 14. Автоматичні тести

```
Tests run: 99, Failures: 0, Errors: 0, Skipped: 0   BUILD SUCCESS
```

| Тест | Що доводить |
|------|-------------|
| `AuditingApiTest` | автор із SecurityContext, NULL без користувача, історія, доступ ADMIN, `@NotAudited` |
| `CustomerImportTest` | створення / оновлення / filter / skip, `batch-import`, логи skip, 409 і `force`, traversal, ролі |

Запуск: `mvn clean test` (H2, без Docker).

---

## Висновки

- `AuditorAware` + `SecurityContext` дають автора змін без ручного коду в сервісах; відсутній користувач обробляється без помилок
- Envers зберігає повну версійну історію: що, коли і ким змінено; зайве поле (`updatedAt`) виключено з історії
- Spring Batch обробляє файл чанками: некоректні рядки пропускаються з номером рядка й причиною, а імпорт доходить до кінця
- імпорт працює від власного identity `batch-import`, тому в audit видно, що зміну зробила система, а не людина
- параметри job (файл + SHA-256) не дозволяють створити дублі, `force` дає свідомий повтор
- ім'я файлу захищене від path traversal, а вся схема створюється версіонованими міграціями
