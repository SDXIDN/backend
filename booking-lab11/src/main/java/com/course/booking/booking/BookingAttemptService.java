package com.course.booking.booking;

import com.course.booking.common.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Демонстрація Propagation. Це окремий біан, тому виклики з BookingService йдуть через Spring-проксі
 * (на відміну від self-invocation, де @Transactional ігнорується).
 *
 * <ul>
 *   <li>MANDATORY — успішний запис МУСИТЬ бути частиною транзакції бронювання: або обоє, або жодного;
 *       виклик поза транзакцією — помилка програміста (IllegalTransactionStateException).</li>
 *   <li>REQUIRES_NEW — запис про невдалу спробу виконується у власній транзакції й комітиться,
 *       навіть якщо зовнішня транзакція відкочується через виняток.</li>
 *   <li>SUPPORTS — читання журналу: працює і в чужій транзакції, і без неї.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class BookingAttemptService {

    private static final int MAX_MESSAGE = 500;

    private final BookingAttemptRepository attemptRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(Long roomId, Long customerId, Long bookingId) {
        save(roomId, customerId, bookingId, BookingAttemptOutcome.SUCCESS, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long roomId, Long customerId, String message) {
        save(roomId, customerId, null, BookingAttemptOutcome.FAILED, message);
    }

    @Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
    public PageResponse<BookingAttemptDto> findPage(Pageable pageable) {
        return PageResponse.from(attemptRepository.findAll(pageable).map(this::toDto));
    }

    private void save(Long roomId, Long customerId, Long bookingId, BookingAttemptOutcome outcome, String message) {
        BookingAttemptEntity entity = new BookingAttemptEntity();
        entity.setRoomId(roomId);
        entity.setCustomerId(customerId);
        entity.setBookingId(bookingId);
        entity.setOutcome(outcome);
        entity.setMessage(message == null || message.length() <= MAX_MESSAGE
                ? message : message.substring(0, MAX_MESSAGE));
        entity.setCreatedAt(LocalDateTime.now());
        attemptRepository.save(entity);
    }

    private BookingAttemptDto toDto(BookingAttemptEntity entity) {
        return new BookingAttemptDto(entity.getId(), entity.getRoomId(), entity.getCustomerId(),
                entity.getBookingId(), entity.getOutcome(), entity.getMessage(), entity.getCreatedAt());
    }
}
