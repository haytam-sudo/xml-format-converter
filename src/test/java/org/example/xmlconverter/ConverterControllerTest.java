package org.example.xmlconverter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConverterControllerTest {

    @Autowired
    MockMvc mvc;

    private final JsonMapper json = JsonMapper.builder().build();
    private final String xsd = FormatConverterServiceTest.sample("library.xsd");
    private final String xml = FormatConverterServiceTest.sample("library.xml");

    private String body(Map<String, ?> map) {
        return json.writeValueAsString(map);
    }

    @Test
    void convertsValidXml() throws Exception {
        mvc.perform(post("/api/convert").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("direction", "XML_TO_YAML", "input", xml, "xsd", xsd))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.validated").value("input"));
    }

    @Test
    void invalidXmlIs422WithErrors() throws Exception {
        mvc.perform(post("/api/convert").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("direction", "XML_TO_JSON", "input", xml.replace("2018-01-06", "yesterday"), "xsd", xsd))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validation.errors[0]").exists());
    }

    @Test
    void malformedJsonInputIs400() throws Exception {
        mvc.perform(post("/api/convert").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("direction", "JSON_TO_XML", "input", "{oops", "xsd", xsd))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void unknownDirectionIs400() throws Exception {
        mvc.perform(post("/api/convert").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("direction", "XML_TO_CSV", "input", xml, "xsd", xsd))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void validateEndpoint() throws Exception {
        mvc.perform(post("/api/validate").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("xml", xml, "xsd", xsd))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void servesTheUi() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/samples/library.xsd")).andExpect(status().isOk());
    }
}
