package com.course.booking.importer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;
import com.course.booking.customer.CustomerEntity;

/** ЛР11 п.8: кожен пропущений рядок логується з номером рядка та причиною. */
@Slf4j
@Component
public class ImportSkipListener implements SkipListener<CustomerCsvRow, CustomerEntity> {

    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException parse) {
            String reason = parse.getCause() != null ? parse.getCause().getMessage() : parse.getMessage();
            log.warn("Import skip: line={} reason=\"{}\" input=\"{}\"", parse.getLineNumber(), reason, parse.getInput());
        } else {
            log.warn("Import skip while reading: {}", t.toString());
        }
    }

    @Override
    public void onSkipInProcess(CustomerCsvRow item, Throwable t) {
        log.warn("Import skip: line={} reason=\"{}\" email=\"{}\"", item.getLineNumber(), t.getMessage(), item.getEmail());
    }

    @Override
    public void onSkipInWrite(CustomerEntity item, Throwable t) {
        log.warn("Import skip while writing: email=\"{}\" reason=\"{}\"", item.getEmail(), t.getMessage());
    }
}
