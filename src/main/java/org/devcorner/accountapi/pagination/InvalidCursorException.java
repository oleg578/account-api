package org.devcorner.accountapi.pagination;

public class InvalidCursorException extends RuntimeException {

    public InvalidCursorException() {
        super("Invalid cursor");
    }
}
