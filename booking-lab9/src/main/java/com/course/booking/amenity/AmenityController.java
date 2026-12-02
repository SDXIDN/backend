package com.course.booking.amenity;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/amenities")
@RequiredArgsConstructor
public class AmenityController {

    private final AmenityService amenityService;

    @GetMapping
    public List<AmenityDto> getAll() {
        return amenityService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AmenityDto create(@Valid @RequestBody AmenityRequest request) {
        return amenityService.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        amenityService.delete(id);
    }
}
