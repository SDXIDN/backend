package com.course.booking.customer;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers/{customerId}/profile")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerProfileService profileService;

    @GetMapping
    public CustomerProfileDto get(@PathVariable Long customerId) {
        return profileService.get(customerId);
    }

    @PutMapping
    public CustomerProfileDto put(@PathVariable Long customerId, @Valid @RequestBody CustomerProfileRequest request) {
        return profileService.upsert(customerId, request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId) {
        profileService.delete(customerId);
    }
}
