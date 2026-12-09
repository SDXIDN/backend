package com.course.booking.importer;

import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ЛР11 п.9: імпорт виконується з власним identity "batch-import", а не від імені адміністратора, який його запустив.
 * Job працює в окремому потоці, де SecurityContext порожній, тому listener кладе туди системну автентифікацію.
 * Саме вона потрапляє у created_by/updated_by та в автора ревізії Envers.
 */
@Component
public class ImportIdentityListener implements JobExecutionListener {

    public static final String IMPORT_IDENTITY = "batch-import";

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                IMPORT_IDENTITY, null, List.of(new SimpleGrantedAuthority("ROLE_BATCH"))));
        SecurityContextHolder.setContext(context);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        SecurityContextHolder.clearContext();
    }
}
