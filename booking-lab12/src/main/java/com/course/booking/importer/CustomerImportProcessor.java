package com.course.booking.importer;

import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.customer.CustomerRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * ЛР11 п.7. Для кожного рядка:
 * 1) перевіряє правила (ті самі Bean Validation-обмеження, що й у REST: CustomerRequest) і дублікати e-mail у файлі;
 * 2) нового клієнта створює;
 * 3) наявного (за e-mail) оновлює, якщо дані відрізняються;
 * 4) якщо нічого не змінилося, повертає null: Spring Batch відфільтровує такий рядок (filterCount).
 *
 * <p>Бін step-scoped: map seenEmails живе лише один крок. Процесор ідемпотентний, бо при skip
 * чанк може бути опрацьований повторно: той самий рядок із тим самим номером дублікатом не вважається.
 */
@Component
@StepScope
@RequiredArgsConstructor
public class CustomerImportProcessor implements ItemProcessor<CustomerCsvRow, CustomerEntity> {

    private final CustomerRepository customerRepository;
    private final Validator validator;

    private final Map<String, Integer> seenEmails = new HashMap<>();

    @Override
    public CustomerEntity process(CustomerCsvRow row) {
        String phone = blankToNull(row.getPhone());
        var violations = validator.validate(new CustomerRequest(row.getFullName(), row.getEmail(), phone));
        if (!violations.isEmpty()) {
            String reason = violations.stream()
                    .map(this::describe)
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new InvalidRowException(row.getLineNumber(), reason);
        }

        String key = row.getEmail().toLowerCase();
        Integer firstLine = seenEmails.putIfAbsent(key, row.getLineNumber());
        if (firstLine != null && firstLine != row.getLineNumber()) {
            throw new InvalidRowException(row.getLineNumber(),
                    "duplicate e-mail in file (first seen on line " + firstLine + ")");
        }

        Optional<CustomerEntity> existing = customerRepository.findByEmailIgnoreCase(row.getEmail());
        if (existing.isEmpty()) {
            CustomerEntity created = new CustomerEntity();
            created.setFullName(row.getFullName());
            created.setEmail(row.getEmail());
            created.setPhone(phone);
            return created;
        }

        CustomerEntity customer = existing.get();
        if (Objects.equals(customer.getFullName(), row.getFullName())
                && Objects.equals(customer.getPhone(), phone)) {
            return null;
        }
        customer.setFullName(row.getFullName());
        customer.setPhone(phone);
        return customer;
    }

    private String describe(ConstraintViolation<CustomerRequest> violation) {
        return violation.getPropertyPath() + " " + violation.getMessage();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
