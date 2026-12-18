package com.kakum.lodge;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Rewrites {@code docs/openapi.json} from the running API. Its name does not end in "Test", so a
 * normal build never runs it; only {@code mvn test -Pupdate-openapi} does.
 */
@SpringBootTest(properties = "springdoc.writer-with-order-by-keys=true")
@AutoConfigureMockMvc
class OpenApiSpecWriter {

  @Autowired private MockMvc mockMvc;

  @Test
  void writeTheSpec() throws Exception {
    String pretty =
        OpenApiSpec.JSON
            .writerWithDefaultPrettyPrinter()
            .writeValueAsString(OpenApiSpec.live(mockMvc));
    Files.writeString(OpenApiSpec.FILE, pretty.replace("\r\n", "\n") + "\n");
  }
}
