package com.course.booking.venue;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface VenueMapper {

    VenueDto toDto(VenueEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    VenueEntity toEntity(VenueRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    void updateEntity(VenueRequest request, @MappingTarget VenueEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patchEntity(VenuePatchRequest request, @MappingTarget VenueEntity entity);
}
