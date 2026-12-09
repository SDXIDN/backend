package com.course.booking.importer;

/** Рядок порушує правила імпорту. Skippable: рядок пропускається, а причина логується. */
public class InvalidRowException extends RuntimeException {

    private final int lineNumber;

    public InvalidRowException(int lineNumber, String reason) {
        super(reason);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
