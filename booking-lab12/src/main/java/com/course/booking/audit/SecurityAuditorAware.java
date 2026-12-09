package com.course.booking.audit;

import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * ЛР11 пп.1-3. Постачає значення для @CreatedBy / @LastModifiedBy.
 *
 * <p>Сценарій "користувача немає" (анонімний запит, системний код): повертається Optional.empty(),
 * тому Spring Data залишає created_by / updated_by рівними NULL, а створення чи зміна сутності НЕ падає.
 * Стовпці в БД свідомо nullable.
 */
@Component
public class SecurityAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        return CurrentUser.name();
    }
}
