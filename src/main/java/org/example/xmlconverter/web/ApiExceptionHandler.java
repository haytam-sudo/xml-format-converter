package org.example.xmlconverter.web;

import org.example.xmlconverter.core.ConversionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    /** Malformed input, a broken XSD, or a tree that cannot be expressed as XML. */
    @ExceptionHandler(ConversionException.class)
    public ResponseEntity<Map<String, String>> conversionFailed(ConversionException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadableRequest(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                "Request body must be JSON with fields direction (XML_TO_JSON, JSON_TO_XML, XML_TO_YAML, "
                        + "YAML_TO_XML), input, xsd and optional rootName"));
    }
}
