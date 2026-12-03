package com.course.booking;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class Lab9ApiTest {

    @Autowired
    private MockMvc mvc;

    private ResultActions send(MockHttpServletRequestBuilder builder, String json) throws Exception {
        return mvc.perform(builder.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long create(String path, String json) throws Exception {
        String body = send(post(path), json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long venue() throws Exception {
        return create("/api/v1/venues", "{\"name\":\"Hall\",\"address\":\"Main 1\",\"city\":\"Lab9City\"}");
    }

    private long room(long venueId) throws Exception {
        return create("/api/v1/rooms",
                "{\"name\":\"R1\",\"capacity\":10,\"hourlyPrice\":100.50,\"venueId\":" + venueId + "}");
    }

    private long customer() throws Exception {
        return create("/api/v1/customers",
                "{\"fullName\":\"Ann\",\"email\":\"lab9." + System.nanoTime() + "@example.com\"}");
    }

    // ---------- OneToOne: профіль клієнта

    @Test
    void customerProfile_putThenGet_andMissingIs404() throws Exception {
        long customerId = customer();

        mvc.perform(get("/api/v1/customers/" + customerId + "/profile")).andExpect(status().isNotFound());

        send(put("/api/v1/customers/" + customerId + "/profile"),
                "{\"preferredLanguage\":\"uk\",\"loyaltyPoints\":10,\"notes\":\"VIP\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(customerId));

        send(put("/api/v1/customers/" + customerId + "/profile"),
                "{\"preferredLanguage\":\"en-US\",\"loyaltyPoints\":20}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/customers/" + customerId + "/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredLanguage").value("en-US"))
                .andExpect(jsonPath("$.loyaltyPoints").value(20));
    }

    @Test
    void customerProfile_invalidBodyAndUnknownCustomer() throws Exception {
        long customerId = customer();

        send(put("/api/v1/customers/" + customerId + "/profile"),
                "{\"preferredLanguage\":\"Ukrainian\",\"loyaltyPoints\":-1}")
                .andExpect(status().isBadRequest());
        send(put("/api/v1/customers/987654/profile"), "{\"preferredLanguage\":\"uk\",\"loyaltyPoints\":1}")
                .andExpect(status().isNotFound());
    }

    @Test
    void customerDelete_removesProfileViaForeignKeyCascade() throws Exception {
        long customerId = customer();
        send(put("/api/v1/customers/" + customerId + "/profile"), "{\"preferredLanguage\":\"uk\",\"loyaltyPoints\":1}")
                .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/customers/" + customerId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/customers/" + customerId + "/profile")).andExpect(status().isNotFound());
    }

    // ---------- ManyToMany: зручності кімнат

    @Test
    void amenities_assignToRoom_andShowInDetails() throws Exception {
        long amenityId = create("/api/v1/amenities", "{\"name\":\"Lab9 Piano " + System.nanoTime() + "\"}");
        long roomId = room(venue());

        send(put("/api/v1/rooms/" + roomId + "/amenities"), "{\"amenityIds\":[" + amenityId + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amenities", hasSize(1)));

        mvc.perform(get("/api/v1/rooms/" + roomId + "/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.venueName").value("Hall"))
                .andExpect(jsonPath("$.amenities", hasSize(1)));

        mvc.perform(delete("/api/v1/amenities/" + amenityId)).andExpect(status().isConflict());

        send(put("/api/v1/rooms/" + roomId + "/amenities"), "{\"amenityIds\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amenities", hasSize(0)));
        mvc.perform(delete("/api/v1/amenities/" + amenityId)).andExpect(status().isNoContent());
    }

    @Test
    void amenities_unknownIdAndDuplicateName() throws Exception {
        long roomId = room(venue());

        send(put("/api/v1/rooms/" + roomId + "/amenities"), "{\"amenityIds\":[999999]}")
                .andExpect(status().isNotFound());

        String name = "Lab9 Unique " + System.nanoTime();
        create("/api/v1/amenities", "{\"name\":\"" + name + "\"}");
        send(post("/api/v1/amenities"), "{\"name\":\"" + name.toUpperCase() + "\"}")
                .andExpect(status().isConflict());
    }

    // ---------- OneToMany: заклад із кімнатами

    @Test
    void venueDetails_listsRoomsOfVenue() throws Exception {
        long venueId = venue();
        room(venueId);
        room(venueId);

        mvc.perform(get("/api/v1/venues/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + venueId + ")].rooms[*].id", hasSize(2)));
    }

    // ---------- Pageable

    @Test
    void bookingsPage_returnsRequestedSlice_andCapsSize() throws Exception {
        long roomId = room(venue());
        long customerId = customer();
        for (int day = 1; day <= 3; day++) {
            send(post("/api/v1/bookings"), "{\"roomId\":" + roomId + ",\"customerId\":" + customerId
                    + ",\"startTime\":\"2032-05-0" + day + "T10:00:00\",\"endTime\":\"2032-05-0" + day + "T11:00:00\"}")
                    .andExpect(status().isCreated());
        }

        mvc.perform(get("/api/v1/bookings/page").param("size", "2").param("sort", "startTime,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content[0].roomName").value("R1"))
                .andExpect(jsonPath("$.content[0].venueName").value("Hall"));

        mvc.perform(get("/api/v1/bookings/page").param("size", "100000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", lessThanOrEqualTo(100)));
    }

    @Test
    void bookingsPage_unknownSortProperty_returns400() throws Exception {
        mvc.perform(get("/api/v1/bookings/page").param("sort", "room.name"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/bookings/page").param("sort", "nope"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void roomsPage_loadsAmenitiesWithTwoStepPagination() throws Exception {
        long venueId = venue();
        long roomId = room(venueId);
        long amenityId = create("/api/v1/amenities", "{\"name\":\"Lab9 Page " + System.nanoTime() + "\"}");
        send(put("/api/v1/rooms/" + roomId + "/amenities"), "{\"amenityIds\":[" + amenityId + "]}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/rooms/page").param("size", "100").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + roomId + ")].amenities[*]", hasSize(1)));
    }

    // ---------- журнал спроб (REQUIRES_NEW)

    @Test
    void bookingAttempts_failedAttemptSurvivesRollback() throws Exception {
        long roomId = room(venue());
        long customerId = customer();
        String json = "{\"roomId\":" + roomId + ",\"customerId\":" + customerId
                + ",\"startTime\":\"2033-01-01T10:00:00\",\"endTime\":\"2033-01-01T12:00:00\"}";
        send(post("/api/v1/bookings"), json).andExpect(status().isCreated());
        send(post("/api/v1/bookings"), json).andExpect(status().isConflict());

        mvc.perform(get("/api/v1/booking-attempts").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.roomId == " + roomId + ")].outcome", hasItem("FAILED")))
                .andExpect(jsonPath("$.content[?(@.roomId == " + roomId + ")].outcome", hasItem("SUCCESS")));
    }
}
