package org.example.xmlconverter.web;

import org.example.xmlconverter.core.ConversionResult;
import org.example.xmlconverter.core.FormatConverterService;
import org.example.xmlconverter.core.ValidationResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ConverterController {

    private final FormatConverterService service;

    public ConverterController(FormatConverterService service) {
        this.service = service;
    }

    /** 200 when the XSD check passes, 422 when it fails (the body still says why, and carries any generated XML). */
    @PostMapping("/convert")
    public ResponseEntity<ConversionResult> convert(@RequestBody ConvertRequest request) {
        ConversionResult result = service.convert(request.direction(), request.input(), request.xsd(), request.rootName());
        return ResponseEntity.status(result.success() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT).body(result);
    }

    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validate(@RequestBody ValidateRequest request) {
        ValidationResult result = service.validate(request.xml(), request.xsd());
        return ResponseEntity.status(result.valid() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT).body(result);
    }
}
