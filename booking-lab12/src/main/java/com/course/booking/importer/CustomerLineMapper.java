package com.course.booking.importer;

import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.item.file.transform.FieldSet;

/**
 * Перетворює рядок CSV на CustomerCsvRow і запам'ятовує номер рядка.
 * Якщо кількість колонок інша (strict-режим токенайзера), кидається виняток, який FlatFileItemReader
 * загортає у FlatFileParseException з номером рядка.
 */
public class CustomerLineMapper implements LineMapper<CustomerCsvRow> {

    private final DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();

    public CustomerLineMapper() {
        tokenizer.setNames("fullName", "email", "phone");
        tokenizer.setStrict(true);
    }

    @Override
    public CustomerCsvRow mapLine(String line, int lineNumber) {
        FieldSet fields = tokenizer.tokenize(line);
        CustomerCsvRow row = new CustomerCsvRow();
        row.setLineNumber(lineNumber);
        row.setFullName(fields.readString("fullName").trim());
        row.setEmail(fields.readString("email").trim());
        row.setPhone(fields.readString("phone").trim());
        return row;
    }
}
