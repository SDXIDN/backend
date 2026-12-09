package com.course.booking.report;

import com.course.booking.booking.BookingRepository;
import com.course.booking.common.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Документи по бронюванню.
 *
 * <ul>
 *   <li>Підтвердження: генерується щоразу (ЛР12 п.2-6).</li>
 *   <li>Рахунок: ідемпотентний (п.7-8). Перший запит генерує PDF і зберігає його в БД, наступні (також після
 *       перезапуску застосунку) повертають збережений файл без повторної генерації. Тому номер, дата видачі й
 *       суми в рахунку не змінюються.</li>
 * </ul>
 *
 * <p>Метод навмисно не транзакційний: дані читаються у короткій read-only транзакції, PDF будується поза нею
 * (з'єднання з БД не тримається під час рендерингу), а збереження йде окремою транзакцією репозиторію.
 */
@Slf4j
@Service
public class BookingDocumentService {

    static final String INVOICE = "INVOICE";

    private final BookingRepository bookingRepository;
    private final BookingDocumentFactory factory;
    private final PdfRenderer renderer;
    private final GeneratedDocumentRepository documentRepository;
    private final TransactionTemplate readOnlyTx;
    private final Clock clock;

    public BookingDocumentService(BookingRepository bookingRepository, BookingDocumentFactory factory,
                                  PdfRenderer renderer, GeneratedDocumentRepository documentRepository,
                                  PlatformTransactionManager transactionManager, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.factory = factory;
        this.renderer = renderer;
        this.documentRepository = documentRepository;
        this.readOnlyTx = new TransactionTemplate(transactionManager);
        this.readOnlyTx.setReadOnly(true);
        this.clock = clock;
    }

    public DocumentResult confirmation(Long bookingId) {
        BookingDocumentModel model = readOnlyTx.execute(status -> factory.confirmation(load(bookingId)));
        byte[] pdf = renderer.render("booking-document", model);
        return new DocumentResult(pdf, "booking-confirmation-" + bookingId + ".pdf", sha256(pdf), false,
                LocalDateTime.now(clock));
    }

    public DocumentResult invoice(Long bookingId) {
        String key = String.valueOf(bookingId);
        Optional<GeneratedDocumentEntity> stored = documentRepository.findByDocTypeAndDocKey(INVOICE, key);
        if (stored.isPresent()) {
            return toResult(stored.get(), true);
        }

        BookingDocumentModel model = readOnlyTx.execute(status -> factory.invoice(load(bookingId)));
        byte[] pdf = renderer.render("booking-document", model);

        GeneratedDocumentEntity entity = new GeneratedDocumentEntity();
        entity.setDocType(INVOICE);
        entity.setDocKey(key);
        entity.setFileName(model.getDocumentNumber() + ".pdf");
        entity.setContent(pdf);
        entity.setSha256(sha256(pdf));
        entity.setCreatedAt(LocalDateTime.now(clock).atOffset(ZoneOffset.UTC).toLocalDateTime());
        try {
            return toResult(documentRepository.saveAndFlush(entity), false);
        } catch (DataIntegrityViolationException e) {
            // паралельний запит уже зберіг рахунок: віддаємо його, щоб усі клієнти бачили один документ
            log.info("Invoice for booking {} was stored concurrently, returning the stored one", bookingId);
            return documentRepository.findByDocTypeAndDocKey(INVOICE, key)
                    .map(existing -> toResult(existing, true))
                    .orElseThrow(() -> e);
        }
    }

    private com.course.booking.booking.BookingEntity load(Long bookingId) {
        return bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found with id: " + bookingId));
    }

    private DocumentResult toResult(GeneratedDocumentEntity entity, boolean fromStore) {
        return new DocumentResult(entity.getContent(), entity.getFileName(), entity.getSha256(), fromStore,
                entity.getCreatedAt());
    }

    static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
