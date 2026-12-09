<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
  <meta charset="UTF-8"/>
  <title>${m.documentTitle} ${m.documentNumber}</title>
  <#include "styles.ftlh">
  <style type="text/css">
    @page { size: A4 portrait; margin: 18mm 16mm 18mm 16mm; font-family: 'DejaVuSans', sans-serif;
      @bottom-center { font-family: 'DejaVuSans', sans-serif; content: "Сторінка " counter(page) " з " counter(pages); font-size: 8pt; color: #52606d; } }
  </style>
</head>
<body>
  <div class="header">
    <table>
      <tr>
        <td><h1>${m.documentTitle}</h1><div class="meta">${m.venueName}</div></td>
        <td class="right meta">№ <b>${m.documentNumber}</b><br/>Дата видачі: ${m.issuedAt}<br/>Часова зона: ${m.zoneLabel}</td>
      </tr>
    </table>
  </div>

  <h2>Бронювання</h2>
  <table class="data">
    <tr><td class="label">Заклад</td><td>${m.venueName}, ${m.venueAddress}, ${m.venueCity}</td></tr>
    <tr><td class="label">Кімната</td><td>${m.roomName}</td></tr>
    <tr><td class="label">Початок</td><td>${m.start}</td></tr>
    <tr><td class="label">Завершення</td><td>${m.end}</td></tr>
    <tr><td class="label">Статус</td><td>${m.status}</td></tr>
  </table>

  <h2>Клієнт</h2>
  <table class="data">
    <tr><td class="label">Ім'я</td><td>${m.customerName}</td></tr>
    <tr><td class="label">Електронна пошта</td><td>${m.customerEmail}</td></tr>
  </table>

  <h2>Послуги</h2>
  <table class="data">
    <thead>
      <tr><th>Опис</th><th class="right">Кількість</th><th class="right">Ціна, ${m.currency}</th><th class="right">Сума, ${m.currency}</th></tr>
    </thead>
    <tbody>
      <#list m.lines as line>
      <tr<#if line?index % 2 == 1> class="alt"</#if>>
        <td>${line.description}</td>
        <td class="right">${line.quantity}</td>
        <td class="right">${line.unitPrice}</td>
        <td class="right">${line.amount}</td>
      </tr>
      </#list>
    </tbody>
  </table>

  <table class="totals">
    <tr><td class="spacer"></td><td>Проміжна сума</td><td class="right">${m.subtotal} ${m.currency}</td></tr>
    <#if m.hasDiscount>
    <tr><td class="spacer"></td><td>Знижка ${m.discountPercent}%</td><td class="right">− ${m.discountAmount} ${m.currency}</td></tr>
    </#if>
    <tr class="grand"><td class="spacer"></td><td>Разом до сплати</td><td class="right">${m.total} ${m.currency}</td></tr>
  </table>

  <#if m.invoice>
  <div class="box">Оплатити до: <b>${m.dueDate}</b>. У призначенні платежу вкажіть номер рахунку ${m.documentNumber}.</div>
  </#if>
  <div class="note">Документ сформовано автоматично й дійсний без підпису.</div>
</body>
</html>
