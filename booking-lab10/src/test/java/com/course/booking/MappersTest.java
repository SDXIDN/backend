package com.course.booking;

import com.course.booking.booking.BookingDto;
import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingMapper;
import com.course.booking.booking.BookingMapperImpl;
import com.course.booking.booking.BookingPatchRequest;
import com.course.booking.booking.BookingStatus;
import com.course.booking.customer.CustomerDto;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerMapper;
import com.course.booking.customer.CustomerPatchRequest;
import com.course.booking.customer.CustomerRequest;
import com.course.booking.room.RoomDto;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomMapper;
import com.course.booking.room.RoomMapperImpl;
import com.course.booking.room.RoomPatchRequest;
import com.course.booking.room.RoomRequest;
import com.course.booking.venue.VenueDto;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueMapper;
import com.course.booking.venue.VenueMapperImpl;
import com.course.booking.venue.VenuePatchRequest;
import com.course.booking.venue.VenueRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MappersTest {

    private final VenueMapper venueMapper = new VenueMapperImpl();
    private final RoomMapper roomMapper = new RoomMapperImpl();
    private final BookingMapper bookingMapper = new BookingMapperImpl();
    private final CustomerMapper customerMapper = new CustomerMapper();

    private static VenueEntity venue(Long id) {
        VenueEntity venue = new VenueEntity();
        venue.setId(id);
        venue.setName("Hall");
        venue.setAddress("Main 1");
        venue.setCity("Kyiv");
        return venue;
    }

    @Test
    void mapStruct_venueToDto_copiesAllFields() {
        VenueDto dto = venueMapper.toDto(venue(3L));

        assertThat(dto).isEqualTo(new VenueDto(3L, "Hall", "Main 1", "Kyiv"));
    }

    @Test
    void mapStruct_venueToEntity_leavesIdEmpty() {
        VenueEntity entity = venueMapper.toEntity(new VenueRequest("A", "B", "C"));

        assertThat(entity.getId()).isNull();
        assertThat(entity.getName()).isEqualTo("A");
    }

    @Test
    void mapStruct_venuePatch_skipsNullFields() {
        VenueEntity entity = venue(1L);

        venueMapper.patchEntity(new VenuePatchRequest(null, null, "Lviv"), entity);

        assertThat(entity.getName()).isEqualTo("Hall");
        assertThat(entity.getCity()).isEqualTo("Lviv");
        assertThat(entity.getId()).isEqualTo(1L);
    }

    @Test
    void mapStruct_venueUpdate_replacesAllFieldsButKeepsId() {
        VenueEntity entity = venue(1L);

        venueMapper.updateEntity(new VenueRequest("N", "M", "L"), entity);

        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getName()).isEqualTo("N");
        assertThat(entity.getAddress()).isEqualTo("M");
        assertThat(entity.getCity()).isEqualTo("L");
    }

    @Test
    void mapStruct_roomToDto_flattensVenueId() {
        RoomEntity room = new RoomEntity();
        room.setId(5L);
        room.setName("R");
        room.setCapacity(10);
        room.setHourlyPrice(new BigDecimal("99.50"));
        room.setVenue(venue(7L));

        RoomDto dto = roomMapper.toDto(room);

        assertThat(dto.venueId()).isEqualTo(7L);
        assertThat(dto.hourlyPrice()).isEqualByComparingTo("99.50");
    }

    @Test
    void mapStruct_roomToEntity_doesNotSetVenue() {
        RoomEntity entity = roomMapper.toEntity(new RoomRequest("R", 4, BigDecimal.TEN, 9L));

        assertThat(entity.getVenue()).isNull();
        assertThat(entity.getCapacity()).isEqualTo(4);
    }

    @Test
    void mapStruct_roomPatch_changesOnlyProvidedFields() {
        RoomEntity room = new RoomEntity();
        room.setName("Old");
        room.setCapacity(10);
        room.setHourlyPrice(BigDecimal.TEN);

        roomMapper.patchEntity(new RoomPatchRequest(null, 99, null, null), room);

        assertThat(room.getName()).isEqualTo("Old");
        assertThat(room.getCapacity()).isEqualTo(99);
        assertThat(room.getHourlyPrice()).isEqualByComparingTo("10");
    }

    @Test
    void mapStruct_bookingToDto_flattensRoomAndCustomerIds() {
        RoomEntity room = new RoomEntity();
        room.setId(2L);
        CustomerEntity customer = new CustomerEntity();
        customer.setId(4L);
        BookingEntity booking = new BookingEntity();
        booking.setId(1L);
        booking.setRoom(room);
        booking.setCustomer(customer);
        booking.setStartTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        booking.setEndTime(LocalDateTime.of(2026, 12, 1, 11, 0));
        booking.setStatus(BookingStatus.CONFIRMED);

        BookingDto dto = bookingMapper.toDto(booking);

        assertThat(dto.roomId()).isEqualTo(2L);
        assertThat(dto.customerId()).isEqualTo(4L);
        assertThat(dto.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void mapStruct_bookingPatch_updatesStatusOnly() {
        BookingEntity booking = new BookingEntity();
        booking.setStartTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        booking.setEndTime(LocalDateTime.of(2026, 12, 1, 11, 0));
        booking.setStatus(BookingStatus.PENDING);

        bookingMapper.patchEntity(new BookingPatchRequest(null, null, null, null, BookingStatus.CANCELLED), booking);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getStartTime()).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    @Test
    void manual_customerToDto_nullReturnsNull() {
        assertThat(customerMapper.toDto(null)).isNull();
        assertThat(customerMapper.toEntity(null)).isNull();
    }

    @Test
    void manual_customerRoundTrip_keepsFields() {
        CustomerEntity entity = customerMapper.toEntity(new CustomerRequest("Ivan", "i@example.com", "+380501234567"));
        entity.setId(3L);

        assertThat(customerMapper.toDto(entity))
                .isEqualTo(new CustomerDto(3L, "Ivan", "i@example.com", "+380501234567"));
    }

    @Test
    void manual_customerUpdate_replacesAllIncludingNullPhone() {
        CustomerEntity entity = customerMapper.toEntity(new CustomerRequest("Old", "o@example.com", "123456789"));

        customerMapper.updateEntity(new CustomerRequest("New", "n@example.com", null), entity);

        assertThat(entity.getFullName()).isEqualTo("New");
        assertThat(entity.getPhone()).isNull();
    }

    @Test
    void manual_customerPatch_skipsNullFields() {
        CustomerEntity entity = customerMapper.toEntity(new CustomerRequest("Old", "o@example.com", "123456789"));

        customerMapper.patchEntity(new CustomerPatchRequest(null, "n@example.com", null), entity);

        assertThat(entity.getFullName()).isEqualTo("Old");
        assertThat(entity.getEmail()).isEqualTo("n@example.com");
        assertThat(entity.getPhone()).isEqualTo("123456789");
    }
}
