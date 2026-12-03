package com.course.booking.customer;

import com.course.booking.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerProfileService {

    private final CustomerProfileRepository profileRepository;
    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public CustomerProfileDto get(Long customerId) {
        return toDto(profileRepository.findById(customerId)
                .orElseThrow(() -> new NotFoundException("Profile not found for customer: " + customerId)));
    }

    /** Створює профіль або повністю замінює наявний (PUT-семантика). */
    @Transactional
    public CustomerProfileDto upsert(Long customerId, CustomerProfileRequest request) {
        CustomerProfileEntity profile = profileRepository.findById(customerId).orElseGet(() -> {
            CustomerEntity customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new NotFoundException("Customer not found with id: " + customerId));
            CustomerProfileEntity created = new CustomerProfileEntity();
            created.setCustomer(customer);
            return created;
        });
        profile.setPreferredLanguage(request.preferredLanguage());
        profile.setLoyaltyPoints(request.loyaltyPoints());
        profile.setNotes(request.notes());
        return toDto(profileRepository.save(profile));
    }

    @Transactional
    public void delete(Long customerId) {
        if (!profileRepository.existsById(customerId)) {
            throw new NotFoundException("Profile not found for customer: " + customerId);
        }
        profileRepository.deleteById(customerId);
    }

    private CustomerProfileDto toDto(CustomerProfileEntity entity) {
        // getId() = customer_id, тому lazy-проксі customer не ініціалізується
        return new CustomerProfileDto(entity.getId(), entity.getPreferredLanguage(),
                entity.getLoyaltyPoints(), entity.getNotes());
    }
}
