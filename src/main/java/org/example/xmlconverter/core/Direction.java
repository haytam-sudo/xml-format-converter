package org.example.xmlconverter.core;

public enum Direction {
    XML_TO_JSON, JSON_TO_XML, XML_TO_YAML, YAML_TO_XML;

    public boolean fromXml() {
        return this == XML_TO_JSON || this == XML_TO_YAML;
    }
}
