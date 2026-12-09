package com.course.booking.venue;

import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VenueService {

    private final VenueRepository venueRepository;
    private final RoomRepository roomRepository;
    private final VenueMapper venueMapper;
    private final VenueDetailsMapper venueDetailsMapper;

    @Transactional(readOnly = true)
    public List<VenueDto> findAll(String city) {
        List<VenueEntity> venues = (city == null || city.isBlank())
                ? venueRepository.findAll()
                : venueRepository.findByCityIgnoreCase(city);
        return venues.stream().map(venueMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public VenueDto findById(Long id) {
        return venueMapper.toDto(getOrThrow(id));
    }

    /** Оптимізований варіант: 1 SQL-запит (join fetch) замість 1 + N. */
    @Transactional(readOnly = true)
    public List<VenueDetailsDto> findAllWithRooms() {
        return venueRepository.findAllWithRooms().stream().map(venueDetailsMapper::toDto).toList();
    }

    @Transactional
    public VenueDto create(VenueRequest request) {
        return venueMapper.toDto(venueRepository.save(venueMapper.toEntity(request)));
    }

    @Transactional
    public VenueDto update(Long id, VenueRequest request) {
        VenueEntity entity = getOrThrow(id);
        venueMapper.updateEntity(request, entity);
        return venueMapper.toDto(venueRepository.save(entity));
    }

    @Transactional
    public VenueDto patch(Long id, VenuePatchRequest request) {
        VenueEntity entity = getOrThrow(id);
        venueMapper.patchEntity(request, entity);
        return venueMapper.toDto(venueRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        if (roomRepository.existsByVenueId(id)) {
            throw new ConflictException("Venue " + id + " still has rooms; delete them first");
        }
        venueRepository.deleteById(id);
    }

    private VenueEntity getOrThrow(Long id) {
        return venueRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Venue not found with id: " + id));
    }
}
