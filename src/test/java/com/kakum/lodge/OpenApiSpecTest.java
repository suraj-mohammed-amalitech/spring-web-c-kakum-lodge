package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Keeps docs/openapi.json equal to what the running API describes.
// After an intended change, run: mvn test -Dtest=OpenApiSpecTest -Dopenapi.update=true
@SpringBootTest(properties = "springdoc.writer-with-order-by-keys=true")
@AutoConfigureMockMvc
class OpenApiSpecTest {

  private static final Path SPEC = Path.of("docs", "openapi.json");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired private MockMvc mockMvc;

  @Test
  void theCommittedSpecMatchesTheApi() throws Exception {
    JsonNode live =
        JSON.readTree(
            mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString());
    if (Boolean.getBoolean("openapi.update")) {
      Files.writeString(
          SPEC, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(live) + "\n");
    }
    assertThat(live).isEqualTo(JSON.readTree(Files.readString(SPEC)));
  }
}
