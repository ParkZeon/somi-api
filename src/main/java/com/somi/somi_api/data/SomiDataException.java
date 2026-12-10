package com.somi.somi_api.data;

/** A data file is missing, unreadable, or not the file we expected. The message is shown to Claude as-is. */
public class SomiDataException extends RuntimeException {

    public SomiDataException(String message) {
        super(message);
    }

    public SomiDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
