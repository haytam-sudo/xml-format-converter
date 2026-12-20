package org.example.xmlconverter.core;

import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/** Validates XML text against an XSD given as text, collecting every error rather than stopping at the first. */
public class XsdValidator {

    /** Compiles the schema; a broken XSD is a {@link ConversionException}, not a validation failure. */
    public Schema compile(String xsd) {
        if (xsd == null || xsd.isBlank()) {
            throw new ConversionException("An XSD schema is required");
        }
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setErrorHandler(null);
            return factory.newSchema(new StreamSource(new StringReader(xsd)));
        } catch (SAXParseException e) {
            throw new ConversionException("Invalid XSD at line %d, column %d: %s"
                    .formatted(e.getLineNumber(), e.getColumnNumber(), e.getMessage()), e);
        } catch (SAXException e) {
            throw new ConversionException("Invalid XSD: " + e.getMessage(), e);
        }
    }

    public ValidationResult validate(String xml, String xsd) {
        return validate(xml, compile(xsd));
    }

    public ValidationResult validate(String xml, Schema schema) {
        List<String> errors = new ArrayList<>();
        Validator validator = schema.newValidator();
        try {
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        } catch (SAXException e) {
            throw new IllegalStateException("Validator could not be configured", e);
        }
        validator.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException e) {
                // warnings do not make a document invalid
            }

            @Override
            public void error(SAXParseException e) {
                errors.add(format(e));
            }

            @Override
            public void fatalError(SAXParseException e) throws SAXException {
                errors.add(format(e));
                throw e;
            }
        });
        try {
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException e) {
            if (errors.isEmpty()) {
                errors.add(e.getMessage());
            }
        } catch (IOException e) {
            throw new ConversionException("Could not read XML for validation: " + e.getMessage(), e);
        }
        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.failed(errors);
    }

    private static String format(SAXParseException e) {
        return "Line %d, column %d: %s".formatted(e.getLineNumber(), e.getColumnNumber(), e.getMessage());
    }
}
