package com.course.booking.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    List<ReviewEntity> findByRoomId(Long roomId);

    boolean existsByRoomId(Long roomId);

    boolean existsByCustomerId(Long customerId);
}
