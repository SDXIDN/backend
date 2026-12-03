package com.course.booking;

import com.course.booking.amenity.AmenityEntity;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerProfileEntity;
import com.course.booking.customer.CustomerProfileRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import com.course.booking.venue.VenueEntity;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** ЛР9 п.2: перевірка мапінгу зв'язків OneToOne, OneToMany/ManyToOne, ManyToMany. */
@DataJpaTest
@ActiveProfiles("h2")
class RelationsTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CustomerProfileRepository profileRepository;
    @Autowired
    private RoomRepository roomRepository;

    private VenueEntity venue() {
        VenueEntity venue = new VenueEntity();
        venue.setName("Hall");
        venue.setAddress("Main 1");
        venue.setCity("Kyiv");
        return em.persistAndFlush(venue);
    }

    private RoomEntity room(VenueEntity venue, String name) {
        RoomEntity room = new RoomEntity();
        room.setName(name);
        room.setCapacity(10);
        room.setHourlyPrice(new BigDecimal("100.00"));
        room.setVenue(venue);
        return em.persistAndFlush(room);
    }

    private AmenityEntity amenity(String name) {
        AmenityEntity amenity = new AmenityEntity();
        amenity.setName(name);
        return em.persistAndFlush(amenity);
    }

    @Test
    void oneToOne_profileSharesPrimaryKeyWithCustomer() {
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName("Ann");
        customer.setEmail("relations.profile@example.com");
        em.persistAndFlush(customer);

        CustomerProfileEntity profile = new CustomerProfileEntity();
        profile.setCustomer(customer);
        profile.setPreferredLanguage("uk");
        profile.setLoyaltyPoints(5);
        profileRepository.saveAndFlush(profile);
        em.clear();

        Optional<CustomerProfileEntity> loaded = profileRepository.findById(customer.getId());

        assertThat(loaded).isPresent();
        assertThat(loaded.get().getId()).isEqualTo(customer.getId());
        assertThat(loaded.get().getLoyaltyPoints()).isEqualTo(5);
    }

    @Test
    void oneToMany_venueSeesRoomsAfterReload() {
        VenueEntity venue = venue();
        room(venue, "A");
        room(venue, "B");
        em.clear();

        VenueEntity loaded = em.find(VenueEntity.class, venue.getId());

        assertThat(loaded.getRooms()).extracting(RoomEntity::getName).containsExactlyInAnyOrder("A", "B");
    }

    @Test
    void manyToOne_roomPointsBackToVenue() {
        VenueEntity venue = venue();
        RoomEntity room = room(venue, "A");
        em.clear();

        assertThat(em.find(RoomEntity.class, room.getId()).getVenue().getId()).isEqualTo(venue.getId());
    }

    @Test
    void manyToMany_roomsShareAmenitiesThroughJoinTable() {
        VenueEntity venue = venue();
        AmenityEntity wifi = amenity("Test Wi-Fi");
        AmenityEntity tv = amenity("Test TV");
        RoomEntity first = room(venue, "A");
        RoomEntity second = room(venue, "B");
        first.getAmenities().add(wifi);
        first.getAmenities().add(tv);
        second.getAmenities().add(wifi);
        em.flush();
        em.clear();

        RoomEntity loadedFirst = roomRepository.findByIdWithDetails(first.getId()).orElseThrow();
        Number links = (Number) entityManager
                .createNativeQuery("select count(*) from room_amenities where amenity_id = " + wifi.getId())
                .getSingleResult();

        assertThat(loadedFirst.getAmenities()).extracting(AmenityEntity::getName)
                .containsExactlyInAnyOrder("Test Wi-Fi", "Test TV");
        assertThat(links.longValue()).isEqualTo(2L);
    }

    @Test
    void roomRepository_existsByAmenityId_detectsUsage() {
        VenueEntity venue = venue();
        AmenityEntity used = amenity("Used amenity");
        AmenityEntity unused = amenity("Unused amenity");
        RoomEntity room = room(venue, "A");
        room.getAmenities().add(used);
        em.flush();

        assertThat(roomRepository.existsByAmenityId(used.getId())).isTrue();
        assertThat(roomRepository.existsByAmenityId(unused.getId())).isFalse();
    }
}
