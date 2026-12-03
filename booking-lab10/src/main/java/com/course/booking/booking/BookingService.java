package com.course.booking.booking;

import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import com.course.booking.common.PageResponse;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final Long NO_BOOKING = -1L;
    /** Дозволені поля сортування сторінки: довільний sort з URL не повинен ставати довільним ORDER BY. */
    private static final Set<String> SORTABLE = Set.of("id", "startTime", "endTime", "status");

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final CustomerRepository customerRepository;
    private final BookingMapper bookingMapper;
    private final BookingDetailsMapper bookingDetailsMapper;
    private final BookingAttemptService attemptService;

    @Transactional(readOnly = true)
    public List<BookingDto> findAll(Long roomId, Long customerId) {
        List<BookingEntity> bookings;
        if (roomId != null && customerId != null) {
            bookings = bookingRepository.findByRoomIdAndCustomerId(roomId, customerId);
        } else if (roomId != null) {
            bookings = bookingRepository.findByRoomId(roomId);
        } else if (customerId != null) {
            bookings = bookingRepository.findByCustomerId(customerId);
        } else {
            bookings = bookingRepository.findAll();
        }
        return bookings.stream().map(bookingMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public BookingDto findById(Long id) {
        return bookingMapper.toDto(getOrThrow(id));
    }

    /**
     * Сторінка бронювань з назвами кімнати, закладу й клієнта одним запитом (join fetch + окремий count).
     */
    @Transactional(readOnly = true)
    public PageResponse<BookingDetailsDto> findPageWithDetails(Pageable pageable) {
        Pageable safe = sanitize(pageable);
        Page<BookingDetailsDto> page = bookingRepository.findPageWithDetails(safe).map(bookingDetailsMapper::toDto);
        return PageResponse.from(page);
    }

    /**
     * REQUIRED (за замовчуванням): уся операція в одній транзакції.
     * Успіх журналюється у ТІЙ САМІЙ транзакції (MANDATORY), невдача — в окремій (REQUIRES_NEW),
     * щоб запис про помилку пережив rollback цього методу.
     */
    @Transactional
    public BookingDto create(BookingRequest request) {
        try {
            BookingEntity entity = bookingMapper.toEntity(request);
            entity.setRoom(getRoomOrThrow(request.roomId()));
            entity.setCustomer(getCustomerOrThrow(request.customerId()));
            applyDefaultStatus(entity);
            verify(entity, NO_BOOKING);
            BookingEntity saved = bookingRepository.save(entity);
            attemptService.recordSuccess(request.roomId(), request.customerId(), saved.getId());
            return bookingMapper.toDto(saved);
        } catch (RuntimeException ex) {
            attemptService.recordFailure(request.roomId(), request.customerId(), ex.getMessage());
            throw ex;
        }
    }

    @Transactional
    public BookingDto update(Long id, BookingRequest request) {
        BookingEntity entity = getOrThrow(id);
        bookingMapper.updateEntity(request, entity);
        entity.setRoom(getRoomOrThrow(request.roomId()));
        entity.setCustomer(getCustomerOrThrow(request.customerId()));
        applyDefaultStatus(entity);
        verify(entity, id);
        return bookingMapper.toDto(bookingRepository.save(entity));
    }

    @Transactional
    public BookingDto patch(Long id, BookingPatchRequest request) {
        BookingEntity entity = getOrThrow(id);
        bookingMapper.patchEntity(request, entity);
        if (request.roomId() != null) {
            entity.setRoom(getRoomOrThrow(request.roomId()));
        }
        if (request.customerId() != null) {
            entity.setCustomer(getCustomerOrThrow(request.customerId()));
        }
        verify(entity, id);
        return bookingMapper.toDto(bookingRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        bookingRepository.deleteById(id);
    }

    private Pageable sanitize(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new IllegalArgumentException("Cannot sort by '" + order.getProperty()
                        + "'; allowed: " + SORTABLE);
            }
        });
        return pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));
    }

    private void applyDefaultStatus(BookingEntity entity) {
        if (entity.getStatus() == null) {
            entity.setStatus(BookingStatus.PENDING);
        }
    }

    private void verify(BookingEntity entity, Long excludeId) {
        if (!entity.getEndTime().isAfter(entity.getStartTime())) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }
        if (entity.getStatus() != BookingStatus.CANCELLED
                && bookingRepository.existsOverlapping(entity.getRoom().getId(), entity.getStartTime(),
                entity.getEndTime(), excludeId, BookingStatus.CANCELLED)) {
            throw new ConflictException("Room " + entity.getRoom().getId() + " is already booked for this time range");
        }
    }

    private BookingEntity getOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Booking not found with id: " + id));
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
