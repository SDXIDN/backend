package com.course.booking.audit;

import org.hibernate.envers.RevisionListener;

/** Записує в ревізію автора з SecurityContext; для імпорту це "batch-import". */
public class AuditRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        ((AuditRevisionEntity) revisionEntity).setUsername(CurrentUser.name().orElse(null));
    }
}
