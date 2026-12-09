package com.course.booking.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<BookingEntity, Long> {

    List<BookingEntity> findByRoomId(Long roomId);

    List<BookingEntity> findByCustomerId(Long customerId);

    List<BookingEntity> findByRoomIdAndCustomerId(Long roomId, Long customerId);

    boolean existsByRoomId(Long roomId);

    boolean existsByCustomerId(Long customerId);

    @Query("""
            select count(b) > 0
            from BookingEntity b
            where b.room.id = :roomId
              and b.status <> :cancelled
              and b.id <> :excludeId
              and b.startTime < :end
              and b.endTime > :start
            """)
    boolean existsOverlapping(@Param("roomId") Long roomId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("excludeId") Long excludeId,
                              @Param("cancelled") BookingStatus cancelled);

    /**
     * Сторінка бронювань разом з room, room.venue та customer ОДНИМ запитом.
     * Усі join fetch тут — до-одного (ToOne), тому пагінація безпечна й виконується в SQL.
     * countQuery задано окремо: count не повинен тягнути join fetch.
     */
    @Query(value = """
            select b
            from BookingEntity b
            join fetch b.room r
            join fetch r.venue
            join fetch b.customer
            """,
            countQuery = "select count(b) from BookingEntity b")
    Page<BookingEntity> findPageWithDetails(Pageable pageable);

    @Query("""
            select b
            from BookingEntity b
            join fetch b.room r
            join fetch r.venue
            join fetch b.customer
            where r.id = :roomId
            order by b.startTime
            """)
    List<BookingEntity> findByRoomIdWithDetails(@Param("roomId") Long roomId);

    @Query("""
            select b
            from BookingEntity b
            join fetch b.room r
            join fetch r.venue
            join fetch b.customer
            where b.id = :id
            """)
    java.util.Optional<BookingEntity> findByIdWithDetails(@Param("id") Long id);

    /** Кількість рядків адмін-звіту (перевіряється проти ліміту до побудови документа). */
    @Query("select count(b) from BookingEntity b where b.startTime >= :from and b.startTime < :to")
    long countForReport(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);

    @Query("""
            select b
            from BookingEntity b
            join fetch b.room r
            join fetch r.venue
            join fetch b.customer
            where b.startTime >= :from and b.startTime < :to
            order by b.startTime, b.id
            """)
    List<BookingEntity> findForReport(@Param("from") java.time.LocalDateTime from,
                                      @Param("to") java.time.LocalDateTime to);
}
