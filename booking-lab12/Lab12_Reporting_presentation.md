---
marp: true
theme: default
paginate: true
title: Лабораторна робота №12 — Reporting
---

# Лабораторна робота №12
## Reporting: FreeMarker, openhtmltopdf, CSV

Проєкт: **booking service** (продовження ЛР11)
Пакет: `com.course.booking.report`

> Мета: клієнт отримує PDF-документ про бронювання, адміністратор вивантажує список у PDF і CSV, а звіт не зупиняє сервіс навіть на великих обсягах.

---

## Завдання

| # | Вимога |
|---|--------|
| 1–2 | FreeMarker + openhtmltopdf; шаблон документа зі стилями через `#include` |
| 3 | Шаблон отримує DTO; дати, зона, знижки, підсумки обчислює Java |
| 4 | Кирилиця: вбудований шрифт, перевірка на старті |
| 5 | Адмін-звіт: номери сторінок, шапка таблиці на кожній сторінці, ліміт рядків |
| 6 | Помилка шаблону/рендерингу: клієнт отримує помилку, а не файл |
| 7–8 | Ідемпотентний документ: збереження й повернення після перезапуску |

---

## Конвеєр створення PDF

```
BookingEntity ──(транзакція)──► BookingDocumentModel (DTO, готові рядки)
                                        │
FreeMarker шаблон (.ftlh + styles) ◄────┘
        │  XHTML
        ▼
openhtmltopdf (PDFBox) + вбудований шрифт ──► byte[] ──► відповідь
```

- дані читаються в короткій read-only транзакції
- PDF будується **поза** транзакцією (з'єднання з БД не тримається)
- результат повністю в пам'яті, поки всі кроки не успішні

---

## Залежності й версія (п.1)

```xml
<openhtmltopdf.version>1.1.65</openhtmltopdf.version>
<dependency>io.github.openhtmltopdf : openhtmltopdf-pdfbox</dependency>
<dependency>org.freemarker : freemarker</dependency>  <!-- версію веде Spring Boot -->
```

- версію openhtmltopdf звірено з Maven Central перед стартом: актуальна лінія **1.1.x** на PDFBox 3
- старі координати `com.openhtmltopdf` (1.0.10) застарілі

---

## Шаблон і стилі (п.2)

`booking-document.ftlh`: шапка, таблиця рядків, підсумок

```html
<head>
  <#include "styles.ftlh">           <!-- стилі в окремому файлі -->
</head>
...
<#list m.lines as line>
  <tr><td>${line.description}</td><td>${line.amount}</td></tr>
</#list>
```

- `.ftlh`: HTML-екранування за замовчуванням, вивід валідний XHTML для рендерера
- `styles.ftlh` підключається і до звіту, і до документа

---

## DTO і обчислення в Java (п.3)

Шаблон **не знає про Entity**: він друкує `BookingDocumentModel`.

| Що | Де обчислюється |
|----|-----------------|
| години (округлення вгору) | `BookingPricing.hours` |
| знижка за балами лояльності 5/10/15% | `BookingPricing.discountPercent` |
| підсумки, округлення `HALF_UP` | `BookingPricing.calculate` |
| UTC → `Europe/Kyiv`, формат дат | `Formats.dateTime`, `app.report.zone` |
| формат сум `1 250,00` | `Formats.money` |

Тест: 10:00 UTC → `12:00` у PDF; 3 год × 100, знижка 10% → `270,00`.

---

## Кирилиця (п.4)

Стандартні шрифти PDF (Helvetica) не мають української: замість літер були б квадрати.

- шрифт DejaVu Sans (звичайний і жирний) лежить у `resources/fonts`
- `useFont(...)` вбудовує **підмножину гліфів** у кожен PDF
- `PdfFonts` на старті: файл є? усі літери алфавіту мають гліфи? інакше **застосунок не запускається**

```java
font.encode("АБВГҐДЕЄЖЗИІЇЙ...");   // IllegalArgumentException, якщо гліфа немає
```

---

## Адмін PDF-звіт (п.5)

- `@page { size: A4 landscape; @bottom-right { content: "Сторінка " counter(page) " з " counter(pages) } }`
- `thead { display: table-header-group }`: шапка таблиці повторюється на кожній сторінці
- `tr { page-break-inside: avoid }`: рядок не розривається між сторінками
- ліміт `app.report.max-rows`: спершу `count`, якщо більше, то **422**

```json
{ "status": 422, "message": "The report would contain 50000 rows, but the limit is 2000.
  Narrow the period with the 'from' and 'to' parameters." }
```

---

## Без напівпорожніх документів (п.6)

Проблема: за замовчуванням FreeMarker друкує помилку в документ і продовжує.

1. `TemplateExceptionHandler.RETHROW_HANDLER`: помилка шаблону кидає виняток
2. PDF збирається в `byte[]`; відповідь починається лише після успіху
3. будь-яка помилка = `ReportGenerationException` → **500 JSON** (`Content-Type: application/json`, навіть якщо `Accept: application/pdf`)
4. невдалий рахунок **не зберігається**

Тести: `broken.ftlh` (немає поля), `malformed.ftlh` (незакритий тег), мок рендерера.

---

## Ідемпотентний рахунок (пп.7–8)

`GET /api/v1/bookings/{id}/invoice.pdf`

| Запит | `X-Document-Source` | Що відбувається |
|-------|---------------------|-----------------|
| перший | `GENERATED` | PDF генерується й зберігається (`generated_documents`) |
| наступні, **і після перезапуску** | `STORED` | повертається той самий файл (однаковий SHA-256) |

- унікальний ключ `(doc_type, doc_key)`; при гонці `DataIntegrityViolation` повертається вже збережений документ
- доказ у тесті: годинник просунуто на добу, а дата видачі й байти не змінились

---

## CSV для таблиць

`GET /api/v1/admin/reports/bookings.csv`: потоково, без ліміту

- курсор БД (`fetchSize=500`) → рядок одразу пишеться у відповідь: пам'ять не залежить від обсягу
- UTF-8 з BOM (Excel бачить кирилицю), екранування за RFC 4180
- **CSV injection**: значення з `= + - @` на початку отримує `'`, щоб Excel не виконав формулу

---

## Перевірка

| Тест | Що доводить |
|------|-------------|
| `BookingPricingTest` | округлення годин, знижки, `HALF_UP` |
| `PdfFontsTest` | fail-fast без шрифту |
| `PdfRendererTest` | PDF з українським текстом; помилки шаблону дають виняток |
| `ReportApiTest` | зона й суми, ідемпотентність, номери сторінок і шапка на кожній, CSV, ролі |
| `ReportLimitTest` | 422 при перевищенні ліміту з конфігурації |
| `ReportFailureTest` | збій рендерингу = JSON-помилка, документ не збережено |

---

## Висновки

- DTO відокремлює шаблон від моделі БД, а обчислення в Java можна покрити юніт-тестами
- вбудований шрифт + перевірка на старті не дозволяють віддати нечитабельний PDF
- документ збирається повністю, а потім віддається: клієнт не бачить напівпорожніх файлів
- ідемпотентність (унікальний ключ + збережений PDF) дає однаковий документ після перезапуску
- CSV через курсор витримує великі вивантаження, ліміт захищає лише важкий PDF
