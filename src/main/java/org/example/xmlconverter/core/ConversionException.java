package org.example.xmlconverter.core;

/** Thrown when an input cannot be parsed or mapped to the target format. */
public class ConversionException extends RuntimeException {
    public ConversionException(String message) {
        super(message);
    }

    public ConversionException(String message, Throwable cause) {
        super(message, cause);
    }
}
