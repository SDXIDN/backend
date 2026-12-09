package com.course.booking.customer;

import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public CustomerDto toDto(CustomerEntity entity) {
        if (entity == null) {
            return null;
        }
        return new CustomerDto(entity.getId(), entity.getFullName(), entity.getEmail(), entity.getPhone());
    }

    public CustomerEntity toEntity(CustomerRequest request) {
        if (request == null) {
            return null;
        }
        CustomerEntity entity = new CustomerEntity();
        entity.setFullName(request.fullName());
        entity.setEmail(request.email());
        entity.setPhone(request.phone());
        return entity;
    }

    public void updateEntity(CustomerRequest request, CustomerEntity entity) {
        entity.setFullName(request.fullName());
        entity.setEmail(request.email());
        entity.setPhone(request.phone());
    }

    public void patchEntity(CustomerPatchRequest request, CustomerEntity entity) {
        if (request.fullName() != null) {
            entity.setFullName(request.fullName());
        }
        if (request.email() != null) {
            entity.setEmail(request.email());
        }
        if (request.phone() != null) {
            entity.setPhone(request.phone());
        }
    }
}
