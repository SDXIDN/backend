package com.course.booking.room;

import com.course.booking.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public List<RoomDto> getAll(@RequestParam(required = false) Long venueId) {
        return roomService.findAll(venueId);
    }

    @GetMapping("/stats")
    public List<RoomStatsDto> getStats(@RequestParam(defaultValue = "0") int minReviews) {
        return roomService.getStats(minReviews);
    }

    @GetMapping("/page")
    public PageResponse<RoomDetailsDto> getPage(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
                                                Pageable pageable) {
        return roomService.findPageWithDetails(pageable);
    }

    @GetMapping("/{id}/details")
    public RoomDetailsDto getDetails(@PathVariable Long id) {
        return roomService.findDetails(id);
    }

    @PutMapping("/{id}/amenities")
    public RoomDetailsDto replaceAmenities(@PathVariable Long id, @Valid @RequestBody RoomAmenitiesRequest request) {
        return roomService.replaceAmenities(id, request.amenityIds());
    }

    @GetMapping("/{id}")
    public RoomDto getById(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto create(@Valid @RequestBody RoomRequest request) {
        return roomService.create(request);
    }

    @PutMapping("/{id}")
    public RoomDto replace(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @PatchMapping("/{id}")
    public RoomDto patch(@PathVariable Long id, @Valid @RequestBody RoomPatchRequest request) {
        return roomService.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        roomService.delete(id);
    }
}
