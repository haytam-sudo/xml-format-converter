package org.example.xmlconverter.core;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Reads JSON into the shared tree model and writes the tree as pretty-printed JSON. */
public class JsonCodec {

    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS) // keep 12.50 from becoming 12.5 or 1.25E1
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    public Object read(String json) {
        if (json == null || json.isBlank()) {
            throw new ConversionException("JSON input is empty");
        }
        try {
            return mapper.readValue(json, Object.class);
        } catch (JacksonException e) {
            throw new ConversionException("Malformed JSON: " + e.getOriginalMessage()
                    + location(e), e);
        }
    }

    public String write(Object tree) {
        return mapper.writeValueAsString(tree);
    }

    private static String location(JacksonException e) {
        var loc = e.getLocation();
        return loc == null ? "" : " (line %d, column %d)".formatted(loc.getLineNr(), loc.getColumnNr());
    }
}
