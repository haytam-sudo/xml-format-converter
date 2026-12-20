package org.example.xmlconverter.core;

/**
 * Result of one conversion.
 *
 * @param success    true when the input XML (for XML_TO_*) or the generated XML (for *_TO_XML) is valid
 * @param direction  the conversion performed
 * @param output     converted text; null when the input XML failed validation and nothing was converted
 * @param validation result of the XSD check that applies to this direction
 * @param validated  which document was checked: "input" (before conversion) or "output" (after)
 */
public record ConversionResult(boolean success, Direction direction, String output,
                               ValidationResult validation, String validated) {
}
