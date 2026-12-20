package org.example.xmlconverter.core;

import org.w3c.dom.Attr;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps between a DOM document and a plain tree of {@code Map}/{@code List}/scalar values,
 * the shared model that the JSON and YAML codecs read and write.
 *
 * <p>Convention:
 * <ul>
 *   <li>The tree is a single-entry map: {@code {rootElementName: value}}.</li>
 *   <li>An element with only text (or nothing) becomes a string.</li>
 *   <li>Attributes become keys prefixed with {@code @}.</li>
 *   <li>Text next to attributes or child elements goes under {@code #text}.</li>
 *   <li>Repeated sibling elements with the same name become a list.</li>
 * </ul>
 * Comments, processing instructions and whitespace-only text are dropped.
 */
public class XmlTreeMapper {

    public static final String ATTRIBUTE_PREFIX = "@";
    public static final String TEXT_KEY = "#text";

    // ---------------------------------------------------------------- XML -> tree

    public Map<String, Object> toTree(Document document) {
        Element root = document.getDocumentElement();
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put(root.getNodeName(), elementValue(root));
        return tree;
    }

    private Object elementValue(Element element) {
        Map<String, Object> map = new LinkedHashMap<>();

        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Attr attr = (Attr) attributes.item(i);
            map.put(ATTRIBUTE_PREFIX + attr.getName(), attr.getValue());
        }

        StringBuilder text = new StringBuilder();
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            switch (child.getNodeType()) {
                case Node.ELEMENT_NODE -> addChild(map, child.getNodeName(), elementValue((Element) child));
                case Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> text.append(child.getNodeValue());
                default -> { /* comments and processing instructions are not data */ }
            }
        }

        String trimmed = text.toString().strip();
        if (map.isEmpty()) {
            return trimmed;
        }
        if (!trimmed.isEmpty()) {
            map.put(TEXT_KEY, trimmed);
        }
        return map;
    }

    /** Same-named siblings collect into a list. Element values built here are never lists, so this is unambiguous. */
    @SuppressWarnings("unchecked")
    private static void addChild(Map<String, Object> map, String name, Object value) {
        Object existing = map.get(name);
        if (existing == null) {
            map.put(name, value);
        } else if (existing instanceof List<?> list) {
            ((List<Object>) list).add(value);
        } else {
            List<Object> list = new ArrayList<>();
            list.add(existing);
            list.add(value);
            map.put(name, list);
        }
    }

    // ---------------------------------------------------------------- tree -> XML

    /**
     * Builds a DOM document from a tree.
     *
     * @param tree     the parsed JSON/YAML value
     * @param rootName root element name to use; when blank, the tree must be a single-entry map
     *                 whose key names the root
     */
    public Document toDocument(Object tree, String rootName) {
        String name;
        Object value;
        if (tree instanceof Map<?, ?> map && map.size() == 1
                && (rootName == null || rootName.isBlank() || rootName.equals(String.valueOf(map.keySet().iterator().next())))) {
            Map.Entry<?, ?> entry = map.entrySet().iterator().next();
            name = String.valueOf(entry.getKey());
            value = entry.getValue();
        } else if (rootName != null && !rootName.isBlank()) {
            name = rootName.strip();
            value = tree;
        } else {
            throw new ConversionException("The input must be an object with exactly one top-level key "
                    + "(the root element name), or you must give a root element name");
        }
        if (name.startsWith(ATTRIBUTE_PREFIX) || name.equals(TEXT_KEY)) {
            throw new ConversionException("The root element name cannot be '" + name + "'");
        }
        if (value instanceof List<?>) {
            throw new ConversionException("The root element '" + name + "' cannot be an array: "
                    + "an XML document has exactly one root element. Wrap the array in an object, "
                    + "e.g. {\"" + name + "\": {\"item\": [...]}}");
        }

        Document document = XmlSupport.newDocumentBuilder().newDocument();
        document.appendChild(createElement(document, name, value, name));
        return document;
    }

    private Element createElement(Document document, String name, Object value, String path) {
        Element element = newElement(document, name, path);
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                Object child = entry.getValue();
                if (key.startsWith(ATTRIBUTE_PREFIX)) {
                    setAttribute(element, key.substring(ATTRIBUTE_PREFIX.length()), child, path);
                } else if (key.equals(TEXT_KEY)) {
                    if (child instanceof Map<?, ?> || child instanceof List<?>) {
                        throw new ConversionException("'" + TEXT_KEY + "' at " + path + " must be a plain value");
                    }
                    if (child != null) {
                        element.appendChild(document.createTextNode(scalarToText(child)));
                    }
                } else if (child instanceof List<?> list) {
                    for (int i = 0; i < list.size(); i++) {
                        Object item = list.get(i);
                        String itemPath = path + "/" + key + "[" + (i + 1) + "]";
                        if (item instanceof List<?>) {
                            throw new ConversionException("Nested arrays cannot be mapped to XML (at " + itemPath + ")");
                        }
                        element.appendChild(createElement(document, key, item, itemPath));
                    }
                } else {
                    element.appendChild(createElement(document, key, child, path + "/" + key));
                }
            }
        } else if (value instanceof List<?>) {
            throw new ConversionException("Nested arrays cannot be mapped to XML (at " + path + ")");
        } else if (value != null) {
            element.appendChild(document.createTextNode(scalarToText(value)));
        }
        return element;
    }

    private static Element newElement(Document document, String name, String path) {
        try {
            return document.createElement(name);
        } catch (DOMException e) {
            throw new ConversionException("'" + name + "' is not a valid XML element name (at " + path + ")");
        }
    }

    private static void setAttribute(Element element, String name, Object value, String path) {
        if (value instanceof Map<?, ?> || value instanceof List<?>) {
            throw new ConversionException("Attribute '@" + name + "' at " + path + " must be a plain value");
        }
        try {
            element.setAttribute(name, value == null ? "" : scalarToText(value));
        } catch (DOMException e) {
            throw new ConversionException("'" + name + "' is not a valid XML attribute name (at " + path + ")");
        }
    }

    private static String scalarToText(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        return value.toString();
    }
}
