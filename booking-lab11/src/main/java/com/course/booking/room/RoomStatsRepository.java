package com.course.booking.room;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class RoomStatsRepository {

    private static final String STATS_SQL = """
            select r.id as room_id,
                   r.name as room_name,
                   coalesce(avg(cast(rv.rating as double precision)), 0) as avg_rating,
                   count(rv.id) as review_count
            from rooms r
            left join reviews rv on rv.room_id = r.id
            group by r.id, r.name
            having count(rv.id) >= ?
            order by avg_rating desc, r.id
            """;

    private final JdbcTemplate jdbcTemplate;

    public List<RoomStatsDto> findStats(int minReviews) {
        return jdbcTemplate.query(STATS_SQL,
                (rs, rowNum) -> new RoomStatsDto(
                        rs.getLong("room_id"),
                        rs.getString("room_name"),
                        rs.getDouble("avg_rating"),
                        rs.getLong("review_count")),
                minReviews);
    }
}
