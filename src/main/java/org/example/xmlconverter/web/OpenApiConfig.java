package org.example.xmlconverter.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI converterOpenApi() {
        return new OpenAPI().info(new Info()
                .title("XML Format Converter API")
                .version("0.0.1")
                .description("Converts XML <-> JSON and XML <-> YAML. XML is validated against the supplied XSD: "
                        + "before conversion when it is the input, after conversion when it is the output."));
    }
}
