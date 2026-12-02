package com.course.booking.venue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VenueRepository extends JpaRepository<VenueEntity, Long> {

    List<VenueEntity> findByCityIgnoreCase(String city);

    /** Усі заклади з кімнатами ОДНИМ запитом (виправлення N+1). */
    @Query("""
            select distinct v
            from VenueEntity v
            left join fetch v.rooms
            order by v.id
            """)
    List<VenueEntity> findAllWithRooms();
}
