package com.course.booking.audit;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Єдине місце, де визначається "хто зараз діє" (ЛР11 п.2): користувач береться з SecurityContext.
 * Користується і AuditorAware (createdBy/updatedBy), і слухач ревізій Envers.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** Порожній Optional, якщо автентифікованого користувача немає (анонім, запуск без запиту). */
    public static Optional<String> name() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return Optional.ofNullable(authentication.getName());
    }
}
