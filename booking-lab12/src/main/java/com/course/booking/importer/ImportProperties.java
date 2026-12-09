package com.course.booking.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.nio.file.Path;

/**
 * Налаштування імпорту (ЛР11 пп.6, 8): розмір чанка та ліміт skip беруться з конфігурації.
 *
 * @param directory  єдина тека, з якої дозволено читати CSV (захист від path traversal)
 * @param chunkSize  скільки рядків обробляється й записується в одній транзакції
 * @param skipLimit  скільки некоректних рядків дозволено пропустити, перш ніж job завершиться помилкою
 */
@ConfigurationProperties(prefix = "app.import")
public record ImportProperties(
        @DefaultValue("./import-data") Path directory,
        @DefaultValue("100") int chunkSize,
        @DefaultValue("10") int skipLimit) {
}
