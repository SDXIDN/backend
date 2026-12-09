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

> Мета: знати, хто і коли створив чи змінив ключові дані, бачити історію змін та безпечно імпортувати великі файли без дублів.

---

## Завдання

| # | Вимога |
|---|--------|
| 1–3 | Audit-поля через Spring Data Auditing і `AuditorAware`; користувач із `SecurityContext`; сценарій без користувача |
| 4 | Історія через Hibernate Envers; одне поле `@NotAudited` |
| 5 | Ендпоінт історії для `ADMIN` |
| 6–8 | Chunk-імпорт CSV (Spring Batch), processor, skip з логуванням |
| 9–11 | Власний identity імпорту, 202 + статус, 409 на повтор |
| 12–13 | Захист від path traversal; схема через міграції Liquibase |

---

## Audit-поля (п.1)

Три сутності: `CustomerEntity`, `RoomEntity`, `BookingEntity` успадковують `AuditableEntity`:

```java
@MappedSuperclass @EntityListeners(AuditingEntityListener.class) @Audited
public abstract class AuditableEntity {
    @CreatedDate     private LocalDateTime createdAt;
    @CreatedBy       private String createdBy;
    @LastModifiedDate @NotAudited private LocalDateTime updatedAt;
    @LastModifiedBy  private String updatedBy;
}
```

`@EnableJpaAuditing` на головному класі; нові стовпці додає міграція `011`.

---

## Користувач із SecurityContext (п.2–3)

```java
@Component
public class SecurityAuditorAware implements AuditorAware<String> {
    public Optional<String> getCurrentAuditor() {
        return CurrentUser.name();      // SecurityContext або Optional.empty()
    }
}
```

**Користувача немає** (анонімний запит): `Optional.empty()` → `created_by` / `updated_by` = `NULL`, збереження **не падає**. Стовпці nullable. Тест: `noUser_auditedEntityIsStillSavedWithNullAuthor`.

Безпека: HTTP Basic, демо-користувачі `admin` (ADMIN) і `user` (USER); решта API відкрите, `/api/v1/admin/**` лише для ADMIN.

---

## Hibernate Envers (п.4)

- `@Audited` на сутностях, таблиці `customers_aud`, `rooms_aud`, `bookings_aud`
- власна ревізія `AuditRevisionEntity` (таблиця `revinfo`): **номер, час, автор**
- автор береться тим самим `CurrentUser` через `RevisionListener`
- зв'язки audited-сутностей з іншими: `NOT_AUDITED` (зберігається лише id), колекції `@NotAudited`

**`@NotAudited` на `updatedAt`:** поле змінюється при кожному збереженні й дублює час ревізії `revtstmp`, тому в історії воно лише додавало б шум. Тест перевіряє: у `customers_aud` немає `updated_at`.

---

## Історія для ADMIN (п.5)

`GET /api/v1/admin/history/{customers|rooms|bookings}/{id}`

```json
[ { "revision": 7, "revisionTime": "2026-12-03T10:15:30",
    "revisionAuthor": "user", "revisionType": "ADD",
    "snapshot": { "fullName": "Version One", ... } },
  { "revision": 8, "revisionAuthor": "admin", "revisionType": "MOD",
    "snapshot": { "fullName": "Version Two", ... } } ]
```

Читає `AuditReader.createQuery().forRevisionsOfEntity(...)`. Без входу — 401, `USER` — 403, невідомий id без історії — 404.

---

## Spring Batch: chunk-імпорт (п.6–8)

`importCustomersJob` → `importCustomersStep`: **reader → processor → writer**

- reader: `FlatFileItemReader`, `CustomerLineMapper` запам'ятовує номер рядка
- processor: валідація (`CustomerRequest`), дублікати e-mail у файлі; новий → створює, наявний → оновлює, без змін → `null` (**filter**)
- writer: `RepositoryItemWriter` (`save`)
- розмір чанка і ліміт skip: `app.import.chunk-size`, `app.import.skip-limit`
- skip: `InvalidRowException`, `FlatFileParseException`; `ImportSkipListener` логує **номер рядка і причину**

---

## Власний identity імпорту (п.9)

```java
public void beforeJob(JobExecution e) {
    context.setAuthentication(new UsernamePasswordAuthenticationToken(
        "batch-import", null, List.of(new SimpleGrantedAuthority("ROLE_BATCH"))));
    SecurityContextHolder.setContext(context);
}
```

Job працює в окремому потоці, де порожній `SecurityContext`. Listener підставляє системного користувача, тому в `created_by`, `updated_by` та в авторі ревізії видно `batch-import`, а не адміністратора.

---

## REST: 202, статус, 409 (п.10–11)

| Запит | Результат |
|-------|-----------|
| `POST /api/v1/admin/imports/customers?fileName=customers.csv` | **202** + `executionId`, `Location` |
| `GET /api/v1/admin/imports/{id}` | статус + лічильники `read`, `write`, `filter`, `skip` |
| повтор того ж файлу | **409** |
| `...&force=true` | новий запуск (свідомий повтор) |

Ідентифікуючі параметри job: ім'я файлу + SHA-256 вмісту. Завершений `JobInstance` з тими самими параметрами Spring Batch не запускає. `force` додає унікальний `runId`.

---

## Path traversal і міграції (п.12–13)

**Ім'я файлу** (`ImportFileResolver`), три рівні:
1. білий список: `^[A-Za-z0-9][A-Za-z0-9._-]*\.csv$` (без слешів і `..`)
2. `normalize()` + шлях лишається всередині `app.import.directory`
3. `toRealPath()`: символічне посилання не виводить за межі

**Схема лише міграціями Liquibase:**
`011` audit-колонки, `012` revinfo та `*_aud`, `013` таблиці Spring Batch. `spring.batch.jdbc.initialize-schema=never`.

---

## Перевірка

| Тест | Що доводить |
|------|-------------|
| `AuditingApiTest` | автор із SecurityContext, `NULL` без користувача, історія, доступ ADMIN, `@NotAudited` |
| `CustomerImportTest` | створення/оновлення/filter/skip, `batch-import`, логи skip, 409 і `force`, traversal, ролі |

Ручна перевірка: запустити застосунок, `POST` імпорту з `admin/admin`, потім `GET` статусу та історії клієнта.

---

## Висновки

- `AuditorAware` + `SecurityContext` дають автора змін без ручного коду в сервісах
- Envers зберігає повну версійну історію: що, коли і ким було змінено
- Spring Batch безпечно обробляє великі файли чанками; некоректні рядки не зупиняють імпорт
- ідемпотентність і захист імені файлу не дають створити дублі й прочитати чужі файли
