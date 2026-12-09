package com.course.booking.importer;

import com.course.booking.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * ЛР11 п.12: захист імені файлу від path traversal.
 * Три рівні: (1) білий список символів, без слешів і "..", лише розширення .csv;
 * (2) normalize + перевірка, що шлях лишається всередині базової теки;
 * (3) toRealPath, щоб символічне посилання не вивело за межі теки.
 */
@Component
@RequiredArgsConstructor
public class ImportFileResolver {

    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}\\.csv$");

    private final ImportProperties properties;

    public Path resolve(String fileName) {
        if (fileName == null || !SAFE_NAME.matcher(fileName).matches()) {
            throw new IllegalArgumentException(
                    "Invalid file name: use only letters, digits, '.', '_' and '-' and the .csv extension");
        }
        Path base = properties.directory().toAbsolutePath().normalize();
        Path candidate = base.resolve(fileName).normalize();
        if (!candidate.startsWith(base)) {
            throw new IllegalArgumentException("File must be inside the import directory");
        }
        if (!Files.isRegularFile(candidate)) {
            throw new NotFoundException("Import file not found: " + fileName);
        }
        try {
            Path real = candidate.toRealPath();
            if (!real.startsWith(base.toRealPath())) {
                throw new IllegalArgumentException("File must be inside the import directory");
            }
            return real;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
