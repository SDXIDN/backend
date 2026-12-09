package com.course.booking.review;

import com.course.booking.common.NotFoundException;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final RoomRepository roomRepository;
    private final CustomerRepository customerRepository;
    private final ReviewMapper reviewMapper;

    @Transactional(readOnly = true)
    public List<ReviewDto> findAll(Long roomId) {
        List<ReviewEntity> reviews = roomId == null ? reviewRepository.findAll() : reviewRepository.findByRoomId(roomId);
        return reviews.stream().map(reviewMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ReviewDto findById(Long id) {
        return reviewMapper.toDto(getOrThrow(id));
    }

    @Transactional
    public ReviewDto create(ReviewRequest request) {
        ReviewEntity entity = reviewMapper.toEntity(request);
        entity.setRoom(getRoomOrThrow(request.roomId()));
        entity.setCustomer(getCustomerOrThrow(request.customerId()));
        return reviewMapper.toDto(reviewRepository.save(entity));
    }

    @Transactional
    public ReviewDto update(Long id, ReviewRequest request) {
        ReviewEntity entity = getOrThrow(id);
        reviewMapper.updateEntity(request, entity);
        entity.setRoom(getRoomOrThrow(request.roomId()));
        entity.setCustomer(getCustomerOrThrow(request.customerId()));
        return reviewMapper.toDto(reviewRepository.save(entity));
    }

    @Transactional
    public ReviewDto patch(Long id, ReviewPatchRequest request) {
        ReviewEntity entity = getOrThrow(id);
        reviewMapper.patchEntity(request, entity);
        return reviewMapper.toDto(reviewRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        reviewRepository.deleteById(id);
    }

    private ReviewEntity getOrThrow(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Review not found with id: " + id));
    }

    private RoomEntity getRoomOrThrow(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Room not found with id: " + id));
    }

    private CustomerEntity getCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer not found with id: " + id));
    }
}
