package com.course.booking.customer;

import com.course.booking.booking.BookingRepository;
import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.review.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final CustomerMapper customerMapper;

    @Transactional(readOnly = true)
    public List<CustomerDto> findAll() {
        return customerRepository.findAll().stream().map(customerMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CustomerDto findById(Long id) {
        return customerMapper.toDto(getOrThrow(id));
    }

    @Transactional
    public CustomerDto create(CustomerRequest request) {
        if (customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Customer with email already exists: " + request.email());
        }
        return customerMapper.toDto(customerRepository.save(customerMapper.toEntity(request)));
    }

    @Transactional
    public CustomerDto update(Long id, CustomerRequest request) {
        CustomerEntity entity = getOrThrow(id);
        if (customerRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ConflictException("Customer with email already exists: " + request.email());
        }
        customerMapper.updateEntity(request, entity);
        return customerMapper.toDto(customerRepository.save(entity));
    }

    @Transactional
    public CustomerDto patch(Long id, CustomerPatchRequest request) {
        CustomerEntity entity = getOrThrow(id);
        if (request.email() != null && customerRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ConflictException("Customer with email already exists: " + request.email());
        }
        customerMapper.patchEntity(request, entity);
        return customerMapper.toDto(customerRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        if (bookingRepository.existsByCustomerId(id) || reviewRepository.existsByCustomerId(id)) {
            throw new ConflictException("Customer " + id + " is referenced by bookings or reviews");
        }
        customerRepository.deleteById(id);
    }

    private CustomerEntity getOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer not found with id: " + id));
    }
}
