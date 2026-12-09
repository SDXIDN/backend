package com.course.booking.audit;

import com.course.booking.booking.BookingDto;
import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingMapper;
import com.course.booking.common.NotFoundException;
import com.course.booking.customer.CustomerDto;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerMapper;
import com.course.booking.room.RoomDto;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Function;

/** Читання історії змін з таблиць *_aud через AuditReader (ЛР11 п.4-5). */
@Service
@RequiredArgsConstructor
public class AuditHistoryService {

    @PersistenceContext
    private EntityManager entityManager;

    private final CustomerMapper customerMapper;
    private final RoomMapper roomMapper;
    private final BookingMapper bookingMapper;

    @Transactional(readOnly = true)
    public List<HistoryEntryDto<CustomerDto>> customerHistory(Long id) {
        return history(CustomerEntity.class, id, customerMapper::toDto);
    }

    @Transactional(readOnly = true)
    public List<HistoryEntryDto<RoomDto>> roomHistory(Long id) {
        return history(RoomEntity.class, id, roomMapper::toDto);
    }

    @Transactional(readOnly = true)
    public List<HistoryEntryDto<BookingDto>> bookingHistory(Long id) {
        return history(BookingEntity.class, id, bookingMapper::toDto);
    }

    private <E, D> List<HistoryEntryDto<D>> history(Class<E> type, Long id, Function<E, D> mapper) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        // (entity, revisionEntity, revisionType) для кожної ревізії, включно з видаленням
        List<?> rows = reader.createQuery()
                .forRevisionsOfEntity(type, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        if (rows.isEmpty() && entityManager.find(type, id) == null) {
            throw new NotFoundException(type.getSimpleName() + " not found with id: " + id);
        }
        return rows.stream().map(row -> {
            Object[] parts = (Object[]) row;
            @SuppressWarnings("unchecked")
            E entity = (E) parts[0];
            AuditRevisionEntity revision = (AuditRevisionEntity) parts[1];
            RevisionType revisionType = (RevisionType) parts[2];
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(revision.getTimestamp()), ZoneOffset.UTC);
            return new HistoryEntryDto<>(revision.getId(), time, revision.getUsername(),
                    label(revisionType), mapper.apply(entity));
        }).toList();
    }

    private String label(RevisionType type) {
        return switch (type) {
            case ADD -> "ADD";
            case MOD -> "MOD";
            case DEL -> "DEL";
        };
    }
}
