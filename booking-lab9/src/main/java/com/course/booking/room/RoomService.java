package com.course.booking.room;

import com.course.booking.amenity.AmenityEntity;
import com.course.booking.amenity.AmenityRepository;
import com.course.booking.booking.BookingRepository;
import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.common.PageResponse;
import com.course.booking.review.ReviewRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final RoomStatsRepository roomStatsRepository;
    private final AmenityRepository amenityRepository;
    private final RoomMapper roomMapper;
    private final RoomDetailsMapper roomDetailsMapper;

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

    @Transactional(readOnly = true)
    public RoomDetailsDto findDetails(Long id) {
        return roomDetailsMapper.toDto(getWithDetailsOrThrow(id));
    }

    /**
     * Пагінація кімнат разом із колекцією amenities у два кроки.
     * Прямий "join fetch r.amenities" + Pageable змусив би Hibernate пагінувати В ПАМ'ЯТІ
     * (попередження HHH90003004), тобто вичитувати всю таблицю. Тому: 1) сторінка id у SQL, 2) join fetch лише для цих id.
     */
    @Transactional(readOnly = true)
    public PageResponse<RoomDetailsDto> findPageWithDetails(Pageable pageable) {
        Page<Long> ids = roomRepository.findIds(pageable);
        if (ids.isEmpty()) {
            return PageResponse.from(new PageImpl<RoomDetailsDto>(List.of(), pageable, ids.getTotalElements()));
        }
        Map<Long, RoomEntity> byId = roomRepository.findAllWithDetailsByIdIn(ids.getContent()).stream()
                .collect(Collectors.toMap(RoomEntity::getId, Function.identity()));
        List<RoomDetailsDto> content = ids.getContent().stream()
                .map(byId::get)
                .map(roomDetailsMapper::toDto)
                .toList();
        return PageResponse.from(new PageImpl<>(content, pageable, ids.getTotalElements()));
    }

    @Transactional
    public RoomDetailsDto replaceAmenities(Long id, List<Long> amenityIds) {
        RoomEntity room = getWithDetailsOrThrow(id);
        Set<Long> wanted = new LinkedHashSet<>(amenityIds);
        List<AmenityEntity> found = amenityRepository.findAllById(wanted);
        if (found.size() != wanted.size()) {
            Set<Long> missing = new LinkedHashSet<>(wanted);
            found.forEach(a -> missing.remove(a.getId()));
            throw new NotFoundException("Amenities not found: " + missing);
        }
        room.getAmenities().removeIf(a -> !wanted.contains(a.getId()));
        room.getAmenities().addAll(found);
        return roomDetailsMapper.toDto(room);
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

    private RoomEntity getWithDetailsOrThrow(Long id) {
        return roomRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new NotFoundException("Room not found with id: " + id));
    }

    private VenueEntity getVenueOrThrow(Long venueId) {
        return venueRepository.findById(venueId)
                .orElseThrow(() -> new NotFoundException("Venue not found with id: " + venueId));
    }
}
