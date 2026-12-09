package com.course.booking.room;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<RoomEntity, Long> {

    List<RoomEntity> findByVenueId(Long venueId);

    boolean existsByVenueId(Long venueId);

    /** Одна кімната разом із venue (ManyToOne) та amenities (ManyToMany) одним запитом. */
    @Query("""
            select distinct r
            from RoomEntity r
            join fetch r.venue
            left join fetch r.amenities
            where r.id = :id
            """)
    Optional<RoomEntity> findByIdWithDetails(@Param("id") Long id);

    /** Крок 2 пагінації: повні дані лише для вже вибраних id сторінки. */
    @Query("""
            select distinct r
            from RoomEntity r
            join fetch r.venue
            left join fetch r.amenities
            where r.id in :ids
            """)
    List<RoomEntity> findAllWithDetailsByIdIn(@Param("ids") Collection<Long> ids);

    /** Крок 1 пагінації: сторінка лише з id (без join fetch колекції, тому пагінація виконується в SQL). */
    @Query(value = "select r.id from RoomEntity r", countQuery = "select count(r) from RoomEntity r")
    Page<Long> findIds(Pageable pageable);

    @Query("select count(r) > 0 from RoomEntity r join r.amenities a where a.id = :amenityId")
    boolean existsByAmenityId(@Param("amenityId") Long amenityId);
}
