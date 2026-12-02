package com.course.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ЛР9 п.7: перевіряє changeSet-и seed на ОКРЕМІЙ in-memory БД (щоб не засмічувати дані інших тестів).
 */
@SpringBootTest
@ActiveProfiles("h2")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:seedtest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.liquibase.contexts=seed"
})
class SeedDataTest {

    @Autowired
    private JdbcTemplate jdbc;

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    @Test
    void seed_generatesLargeConsistentDataset() {
        assertThat(count("venues")).isEqualTo(50);
        assertThat(count("rooms")).isEqualTo(500);
        assertThat(count("customers")).isEqualTo(2000);
        assertThat(count("bookings")).isEqualTo(50_000);
        assertThat(count("reviews")).isEqualTo(5_000);
        assertThat(count("room_amenities")).isPositive();
    }

    @Test
    void seed_neverOverlapsBookingsInSameRoom() {
        Long overlaps = jdbc.queryForObject("""
                select count(*) from bookings a join bookings b
                  on a.room_id = b.room_id and a.id < b.id
                 and a.start_time < b.end_time and a.end_time > b.start_time
                """, Long.class);
        assertThat(overlaps).isZero();
    }
}
