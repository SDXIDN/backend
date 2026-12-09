package com.course.booking.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingAttemptRepository extends JpaRepository<BookingAttemptEntity, Long> {

    List<BookingAttemptEntity> findByRoomIdOrderByIdAsc(Long roomId);
}
