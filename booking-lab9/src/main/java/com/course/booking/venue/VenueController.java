package com.course.booking.venue;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    @GetMapping
    public List<VenueDto> getAll(@RequestParam(required = false) String city) {
        return venueService.findAll(city);
    }

    @GetMapping("/details")
    public List<VenueDetailsDto> getAllWithRooms() {
        return venueService.findAllWithRooms();
    }

    @GetMapping("/{id}")
    public VenueDto getById(@PathVariable Long id) {
        return venueService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenueDto create(@Valid @RequestBody VenueRequest request) {
        return venueService.create(request);
    }

    @PutMapping("/{id}")
    public VenueDto replace(@PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return venueService.update(id, request);
    }

    @PatchMapping("/{id}")
    public VenueDto patch(@PathVariable Long id, @Valid @RequestBody VenuePatchRequest request) {
        return venueService.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        venueService.delete(id);
    }
}
