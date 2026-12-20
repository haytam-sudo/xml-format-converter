package org.example.xmlconverter.web;

import org.example.xmlconverter.core.ConversionResult;
import org.example.xmlconverter.core.FormatConverterService;
import org.example.xmlconverter.core.ValidationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Converter", description = "XML <-> JSON / YAML conversion with XSD validation")
public class ConverterController {

    private final FormatConverterService service;

    public ConverterController(FormatConverterService service) {
        this.service = service;
    }

    /** 200 when the XSD check passes, 422 when it fails (the body still says why, and carries any generated XML). */
    @Operation(summary = "Convert a document",
            description = "XML_TO_JSON / XML_TO_YAML validate the input XML against the XSD before converting; "
                    + "JSON_TO_XML / YAML_TO_XML validate the generated XML after converting. "
                    + "Mapping: attributes are '@name' keys, text beside attributes or children is '#text', "
                    + "repeated elements are arrays.")
    @ApiResponse(responseCode = "200", description = "Converted, and the XML passed the XSD")
    @ApiResponse(responseCode = "422", description = "The XSD check failed: validation.errors lists each error. "
            + "output is null for XML_TO_*, and holds the generated XML for *_TO_XML")
    @ApiResponse(responseCode = "400", description = "Malformed input, invalid XSD, or data that cannot be XML",
            content = @Content(schema = @Schema(example = "{\"error\": \"Malformed JSON: ...\"}")))
    @PostMapping("/convert")
    public ResponseEntity<ConversionResult> convert(@RequestBody ConvertRequest request) {
        ConversionResult result = service.convert(request.direction(), request.input(), request.xsd(), request.rootName());
        return ResponseEntity.status(result.success() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT).body(result);
    }

    @Operation(summary = "Validate XML against an XSD without converting")
    @ApiResponse(responseCode = "200", description = "The XML is valid")
    @ApiResponse(responseCode = "422", description = "The XML is invalid or not well-formed; errors lists each problem")
    @ApiResponse(responseCode = "400", description = "Missing XML, or the XSD is invalid",
            content = @Content(schema = @Schema(example = "{\"error\": \"Invalid XSD at line 3, column 5: ...\"}")))
    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validate(@RequestBody ValidateRequest request) {
        ValidationResult result = service.validate(request.xml(), request.xsd());
        return ResponseEntity.status(result.valid() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT).body(result);
    }
}
