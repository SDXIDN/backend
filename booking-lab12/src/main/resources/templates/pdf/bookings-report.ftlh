<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
  <meta charset="UTF-8"/>
  <title>${m.title}</title>
  <#include "styles.ftlh">
  <style type="text/css">
    @page { size: A4 landscape; margin: 16mm 12mm 16mm 12mm; font-family: 'DejaVuSans', sans-serif;
      @top-left { font-family: 'DejaVuSans', sans-serif; content: "${m.title}"; font-size: 8pt; color: #52606d; }
      @bottom-right { font-family: 'DejaVuSans', sans-serif; content: "Сторінка " counter(page) " з " counter(pages); font-size: 8pt; color: #52606d; } }
  </style>
</head>
<body>
  <div class="header">
    <h1>${m.title}</h1>
    <div class="meta">Період: ${m.period} · Сформовано: ${m.generatedAt} (${m.zoneLabel}) · Рядків: ${m.rowCount}</div>
  </div>

  <table class="data">
    <thead>
      <tr>
        <th>№</th><th>Заклад</th><th>Кімната</th><th>Клієнт</th><th>Початок</th><th>Завершення</th><th>Статус</th><th class="right">Сума, ${m.currency}</th>
      </tr>
    </thead>
    <tbody>
      <#list m.rows as r>
      <tr<#if r?index % 2 == 1> class="alt"</#if>>
        <td>${r.id?c}</td><td>${r.venue}</td><td>${r.room}</td><td>${r.customer}</td>
        <td>${r.start}</td><td>${r.end}</td><td>${r.status}</td><td class="right">${r.amount}</td>
      </tr>
      </#list>
    </tbody>
  </table>

  <table class="totals">
    <tr class="grand"><td class="spacer"></td><td>Разом (без урахування знижок)</td><td class="right">${m.totalAmount} ${m.currency}</td></tr>
  </table>
</body>
</html>
