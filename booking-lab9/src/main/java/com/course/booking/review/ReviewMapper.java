package com.course.booking.review;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface ReviewMapper {

    @Mapping(source = "room.id", target = "roomId")
    @Mapping(source = "customer.id", target = "customerId")
    ReviewDto toDto(ReviewEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "room", ignore = true)
    @Mapping(target = "customer", ignore = true)
    ReviewEntity toEntity(ReviewRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "room", ignore = true)
    @Mapping(target = "customer", ignore = true)
    void updateEntity(ReviewRequest request, @MappingTarget ReviewEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "room", ignore = true)
    @Mapping(target = "customer", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patchEntity(ReviewPatchRequest request, @MappingTarget ReviewEntity entity);
}
