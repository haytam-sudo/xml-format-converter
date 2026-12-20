# XML Format Converter

A Spring Boot web app that converts **XML ↔ JSON** and **XML ↔ YAML**, with XSD validation on the XML side of every conversion.

- XML is parsed with the **DOM** parser (`javax.xml.parsers`), hardened against XXE (DOCTYPEs refused, no external entities).
- **Before** converting XML → JSON/YAML, the input XML is validated against the XSD (`javax.xml.validation`). Invalid XML is not converted.
- **After** converting JSON/YAML → XML, the generated XML is validated against the XSD and the result is shown with the XML.

## Run

```bash
mvn spring-boot:run
# or
mvn package && java -jar target/xml-format-converter-0.0.1-SNAPSHOT.jar
```

Open http://localhost:8080, pick a direction, click **Load sample**, then **Convert**.

## Mapping rules

| XML                                   | JSON / YAML                              |
|---------------------------------------|------------------------------------------|
| root element `<library>`              | single top-level key `library`           |
| attribute `city="Rabat"`              | `"@city": "Rabat"`                       |
| text-only element `<name>X</name>`    | `"name": "X"`                            |
| text beside attributes/children       | `"#text": "45.50"`                       |
| repeated `<author>` siblings          | array `"author": ["A", "B"]`             |
| empty element `<x/>`                  | `""` (and `null` → empty element)        |

All XML values become strings; the XSD decides the types. In YAML, plain scalars are read as text
(`2024-01-05` stays a date string, `007` keeps its zeros). Comments, processing instructions and
whitespace-only text are dropped. Siblings with the same name are grouped, so an interleaved
order like `a, b, a` comes back as `a, a, b`.

For JSON/YAML whose top level is not a single-key object, give a **root element** name and the
whole document is wrapped in it.

## REST API

Interactive docs (Swagger UI): http://localhost:8080/swagger-ui.html, also linked from the app's header.
The OpenAPI description is at `/v3/api-docs` (JSON) and `/v3/api-docs.yaml`.

`POST /api/convert`

```json
{ "direction": "XML_TO_JSON", "input": "<library>…</library>", "xsd": "<xs:schema>…", "rootName": null }
```

`direction` is one of `XML_TO_JSON`, `JSON_TO_XML`, `XML_TO_YAML`, `YAML_TO_XML`.

| Status | Meaning |
|--------|---------|
| 200 | Converted; the XML passed the XSD |
| 422 | XSD check failed: `validation.errors` lists each error with line/column. For `XML_TO_*` `output` is `null`; for `*_TO_XML` it holds the generated XML |
| 400 | `{"error": …}`: malformed input, invalid XSD, or data that cannot be XML (nested arrays, invalid names) |

Response:

```json
{ "success": true, "direction": "XML_TO_JSON", "output": "{…}",
  "validation": { "valid": true, "errors": [] }, "validated": "input" }
```

`POST /api/validate` with `{ "xml": "…", "xsd": "…" }` validates without converting (200 / 422).

## Layout

```
core/   XmlSupport (DOM parse/serialize), XsdValidator, XmlTreeMapper (DOM ↔ Map/List tree),
        JsonCodec (Jackson 3), YamlCodec (SnakeYAML), FormatConverterService
web/    ConverterController, ApiExceptionHandler, request records
static/ index.html (UI) and samples/ (library.xsd, .xml, .json, .yaml)
```

## Diagrams

PlantUML sources and rendered PNG/SVG are in [`docs/diagrams`](docs/diagrams).

| Diagram | Source |
|---------|--------|
| Use cases | [use-case.puml](docs/diagrams/use-case.puml) |
| Classes | [class.puml](docs/diagrams/class.puml) |
| Sequence: XML → JSON/YAML (validate input first) | [sequence-xml-to-json-yaml.puml](docs/diagrams/sequence-xml-to-json-yaml.puml) |
| Sequence: JSON/YAML → XML (validate output after) | [sequence-json-yaml-to-xml.puml](docs/diagrams/sequence-json-yaml-to-xml.puml) |

![Use cases](docs/diagrams/use-case.png)
![Classes](docs/diagrams/class.png)
![XML to JSON/YAML](docs/diagrams/sequence-xml-to-json-yaml.png)
![JSON/YAML to XML](docs/diagrams/sequence-json-yaml-to-xml.png)

Re-render after editing (no Graphviz needed, the diagrams use PlantUML's built-in layout):

```bash
java -jar plantuml.jar -tpng -tsvg docs/diagrams/*.puml
```
