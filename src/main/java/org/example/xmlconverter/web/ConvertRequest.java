package org.example.xmlconverter.web;

import org.example.xmlconverter.core.Direction;

/**
 * @param direction one of XML_TO_JSON, JSON_TO_XML, XML_TO_YAML, YAML_TO_XML
 * @param input     the document to convert
 * @param xsd       the schema the XML side must satisfy
 * @param rootName  optional root element name for JSON/YAML input that is not a single-key object
 */
public record ConvertRequest(Direction direction, String input, String xsd, String rootName) {
}
