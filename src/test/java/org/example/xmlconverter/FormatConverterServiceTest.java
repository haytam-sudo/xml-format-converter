package org.example.xmlconverter;

import org.example.xmlconverter.core.ConversionException;
import org.example.xmlconverter.core.ConversionResult;
import org.example.xmlconverter.core.Direction;
import org.example.xmlconverter.core.FormatConverterService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FormatConverterServiceTest {

    private final FormatConverterService service = new FormatConverterService();
    private final String xsd = sample("library.xsd");
    private final String xml = sample("library.xml");

    static String sample(String name) {
        try (InputStream in = FormatConverterServiceTest.class.getResourceAsStream("/static/samples/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void xmlToJsonMapsAttributesTextAndRepeatedElements() {
        ConversionResult result = service.convert(Direction.XML_TO_JSON, xml, xsd, null);
        assertTrue(result.success());
        assertEquals("input", result.validated());
        String json = result.output();
        assertTrue(json.contains("\"@city\" : \"Rabat\""), json);
        assertTrue(json.contains("\"#text\" : \"45.50\""), json);
        assertTrue(json.contains("\"author\" : [ \"Eric Freeman\", \"Elisabeth Robson\" ]"), json);
    }

    @Test
    void xmlToJsonAndBackIsValid() {
        String json = service.convert(Direction.XML_TO_JSON, xml, xsd, null).output();
        ConversionResult back = service.convert(Direction.JSON_TO_XML, json, xsd, null);
        assertTrue(back.success(), back.validation().errors().toString());
        assertTrue(back.output().contains("<price currency=\"EUR\">45.50</price>"), back.output());
        assertTrue(back.output().startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<library"), back.output());
    }

    @Test
    void xmlToYamlAndBackIsValid() {
        String yaml = service.convert(Direction.XML_TO_YAML, xml, xsd, null).output();
        assertTrue(yaml.contains("published: 2018-01-06"), yaml);
        ConversionResult back = service.convert(Direction.YAML_TO_XML, yaml, xsd, null);
        assertTrue(back.success(), back.validation().errors().toString());
        assertTrue(back.output().contains("<published>2018-01-06</published>"), back.output());
    }

    @Test
    void sampleJsonAndYamlConvertToValidXml() {
        ConversionResult fromJson = service.convert(Direction.JSON_TO_XML, sample("library.json"), xsd, null);
        assertTrue(fromJson.success(), fromJson.validation().errors().toString());
        assertTrue(fromJson.output().contains("<price currency=\"MAD\">420.00</price>"), fromJson.output());

        ConversionResult fromYaml = service.convert(Direction.YAML_TO_XML, sample("library.yaml"), xsd, null);
        assertTrue(fromYaml.success(), fromYaml.validation().errors().toString());
        // YAML plain scalars stay text: the date is not turned into a timestamp, 54.00 keeps its zeros
        assertTrue(fromYaml.output().contains("<published>1994-10-31</published>"), fromYaml.output());
        assertTrue(fromYaml.output().contains(">54.00</price>"), fromYaml.output());
    }

    @Test
    void invalidInputXmlIsNotConverted() {
        String bad = xml.replace("currency=\"EUR\"", "currency=\"GBP\"");
        ConversionResult result = service.convert(Direction.XML_TO_JSON, bad, xsd, null);
        assertFalse(result.success());
        assertNull(result.output());
        assertEquals("input", result.validated());
        assertTrue(result.validation().errors().get(0).contains("GBP"), result.validation().errors().toString());
    }

    @Test
    void generatedXmlThatBreaksTheSchemaIsReportedWithTheOutput() {
        String json = """
                {"library": {"name": "X", "book": {"@isbn": "bad", "title": "T", "author": "A",
                  "published": "not-a-date", "price": {"@currency": "EUR", "#text": 1}, "available": "yes"}}}
                """;
        ConversionResult result = service.convert(Direction.JSON_TO_XML, json, xsd, null);
        assertFalse(result.success());
        assertNotNull(result.output());
        assertEquals("output", result.validated());
        assertTrue(result.validation().errors().size() >= 3, result.validation().errors().toString());
    }

    @Test
    void rootNameWrapsJsonWithoutASingleRootKey() {
        String json = """
                {"name": "N", "book": {"@isbn": "978-0000000000", "title": "T", "author": "A",
                  "published": "2020-01-01", "price": {"@currency": "USD", "#text": 9.5}, "available": false}}
                """;
        assertThrows(ConversionException.class, () -> service.convert(Direction.JSON_TO_XML, json, xsd, null));
        ConversionResult result = service.convert(Direction.JSON_TO_XML, json, xsd, "library");
        assertTrue(result.success(), result.validation().errors().toString());
    }

    @Test
    void malformedInputsAreConversionErrors() {
        assertThrows(ConversionException.class, () -> service.convert(Direction.JSON_TO_XML, "{\"a\": ", xsd, null));
        assertThrows(ConversionException.class, () -> service.convert(Direction.YAML_TO_XML, "a: [1, 2", xsd, null));
        assertThrows(ConversionException.class, () -> service.convert(Direction.XML_TO_JSON, xml, "<xs:schema", null));
        assertThrows(ConversionException.class, () -> service.convert(Direction.JSON_TO_XML, "{\"bad name\": 1}", xsd, null));
        assertThrows(ConversionException.class, () -> service.convert(Direction.JSON_TO_XML, "{\"r\": [1, 2]}", xsd, null));
    }

    @Test
    void malformedXmlIsReportedAsInvalidInput() {
        ConversionResult result = service.convert(Direction.XML_TO_YAML, "<library><name>x</library>", xsd, null);
        assertFalse(result.success());
        assertFalse(result.validation().errors().isEmpty());
    }

    @Test
    void doctypeAndExternalEntitiesAreRefused() {
        String xxe = """
                <?xml version="1.0"?>
                <!DOCTYPE library [<!ENTITY x SYSTEM "file:///etc/passwd">]>
                <library><name>&x;</name></library>
                """;
        ConversionResult result = service.convert(Direction.XML_TO_JSON, xxe, xsd, null);
        assertFalse(result.success());
        assertNull(result.output());
    }
}
