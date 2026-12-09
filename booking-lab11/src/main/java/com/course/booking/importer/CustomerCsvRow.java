package com.course.booking.importer;

import lombok.Getter;
import lombok.Setter;

/** Один рядок CSV разом з номером рядка у файлі (потрібен для логування skip). */
@Getter
@Setter
public class CustomerCsvRow {

    /** Номер рядка у файлі, рахуючи заголовок як рядок 1. */
    private int lineNumber;
    private String fullName;
    private String email;
    private String phone;
}
