package com.course.booking.amenity;

import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AmenityService {

    private final AmenityRepository amenityRepository;
    private final RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public List<AmenityDto> findAll() {
        return amenityRepository.findAll(Sort.by("name")).stream().map(this::toDto).toList();
    }

    @Transactional
    public AmenityDto create(AmenityRequest request) {
        String name = request.name().trim();
        if (amenityRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Amenity already exists: " + name);
        }
        AmenityEntity entity = new AmenityEntity();
        entity.setName(name);
        return toDto(amenityRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        if (!amenityRepository.existsById(id)) {
            throw new NotFoundException("Amenity not found with id: " + id);
        }
        if (roomRepository.existsByAmenityId(id)) {
            throw new ConflictException("Amenity " + id + " is used by rooms");
        }
        amenityRepository.deleteById(id);
    }

    private AmenityDto toDto(AmenityEntity entity) {
        return new AmenityDto(entity.getId(), entity.getName());
    }
}
