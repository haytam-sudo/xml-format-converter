package org.example.xmlconverter.core;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;

import javax.xml.validation.Schema;

/**
 * XML &lt;-&gt; JSON and XML &lt;-&gt; YAML conversion.
 *
 * <ul>
 *   <li>From XML: the input is validated against the XSD first; invalid XML is not converted.</li>
 *   <li>To XML: the generated XML is validated against the XSD and returned with the outcome.</li>
 * </ul>
 */
@Service
public class FormatConverterService {

    private final XsdValidator validator = new XsdValidator();
    private final XmlTreeMapper mapper = new XmlTreeMapper();
    private final JsonCodec json = new JsonCodec();
    private final YamlCodec yaml = new YamlCodec();

    public ConversionResult convert(Direction direction, String input, String xsd, String rootName) {
        if (direction == null) {
            throw new ConversionException("A conversion direction is required");
        }
        Schema schema = validator.compile(xsd);
        return direction.fromXml()
                ? fromXml(direction, input, schema)
                : toXml(direction, input, schema, rootName);
    }

    public ValidationResult validate(String xml, String xsd) {
        if (xml == null || xml.isBlank()) {
            throw new ConversionException("XML input is empty");
        }
        return validator.validate(xml, validator.compile(xsd));
    }

    private ConversionResult fromXml(Direction direction, String xml, Schema schema) {
        if (xml == null || xml.isBlank()) {
            throw new ConversionException("XML input is empty");
        }
        ValidationResult before = validator.validate(xml, schema);
        if (!before.valid()) {
            return new ConversionResult(false, direction, null, before, "input");
        }
        Document document = XmlSupport.parse(xml);
        Object tree = mapper.toTree(document);
        String output = direction == Direction.XML_TO_JSON ? json.write(tree) : yaml.write(tree);
        return new ConversionResult(true, direction, output, before, "input");
    }

    private ConversionResult toXml(Direction direction, String input, Schema schema, String rootName) {
        Object tree = direction == Direction.JSON_TO_XML ? json.read(input) : yaml.read(input);
        String xml = XmlSupport.toXmlString(mapper.toDocument(tree, rootName));
        ValidationResult after = validator.validate(xml, schema);
        return new ConversionResult(after.valid(), direction, xml, after, "output");
    }
}
