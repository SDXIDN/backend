package com.course.booking.booking;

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
}
