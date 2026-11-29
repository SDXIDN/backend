package com.course.booking.room;

import com.course.booking.booking.BookingRepository;
import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.review.ReviewRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final RoomStatsRepository roomStatsRepository;
    private final RoomMapper roomMapper;

    @Transactional(readOnly = true)
    public List<RoomDto> findAll(Long venueId) {
        List<RoomEntity> rooms = venueId == null ? roomRepository.findAll() : roomRepository.findByVenueId(venueId);
        return rooms.stream().map(roomMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RoomDto findById(Long id) {
        return roomMapper.toDto(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<RoomStatsDto> getStats(int minReviews) {
        return roomStatsRepository.findStats(Math.max(0, minReviews));
    }

    @Transactional
    public RoomDto create(RoomRequest request) {
        RoomEntity entity = roomMapper.toEntity(request);
        entity.setVenue(getVenueOrThrow(request.venueId()));
        return roomMapper.toDto(roomRepository.save(entity));
    }

    @Transactional
    public RoomDto update(Long id, RoomRequest request) {
        RoomEntity entity = getOrThrow(id);
        roomMapper.updateEntity(request, entity);
        entity.setVenue(getVenueOrThrow(request.venueId()));
        return roomMapper.toDto(roomRepository.save(entity));
    }

    @Transactional
    public RoomDto patch(Long id, RoomPatchRequest request) {
        RoomEntity entity = getOrThrow(id);
        roomMapper.patchEntity(request, entity);
        if (request.venueId() != null) {
            entity.setVenue(getVenueOrThrow(request.venueId()));
        }
        return roomMapper.toDto(roomRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        if (bookingRepository.existsByRoomId(id) || reviewRepository.existsByRoomId(id)) {
            throw new ConflictException("Room " + id + " is referenced by bookings or reviews");
        }
        roomRepository.deleteById(id);
    }

    private RoomEntity getOrThrow(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Room not found with id: " + id));
    }

    private VenueEntity getVenueOrThrow(Long venueId) {
        return venueRepository.findById(venueId)
                .orElseThrow(() -> new NotFoundException("Venue not found with id: " + venueId));
    }
}
