package org.example.xmlconverter.core;

import java.util.List;

/**
 * Outcome of validating an XML document against an XSD.
 *
 * @param valid  true when no errors were reported
 * @param errors human-readable messages, each prefixed with line:column when known
 */
public record ValidationResult(boolean valid, List<String> errors) {

    public static ValidationResult ok() {
        return new ValidationResult(true, List.of());
    }

    public static ValidationResult failed(List<String> errors) {
        return new ValidationResult(false, List.copyOf(errors));
    }
}
