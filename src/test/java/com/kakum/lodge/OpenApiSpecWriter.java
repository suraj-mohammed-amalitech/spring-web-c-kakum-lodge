package com.kakum.lodge;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Rewrites {@code docs/openapi.json} from the running API. Two guards keep a normal build from
 * running it: its name does not end in "Test", and it skips itself unless the system property
 * {@value #UPDATE_PROPERTY} is {@code true}. Only {@code mvn test -Pupdate-openapi} sets both.
 */
@SpringBootTest(properties = "springdoc.writer-with-order-by-keys=true")
@AutoConfigureMockMvc
class OpenApiSpecWriter {

  static final String UPDATE_PROPERTY = "openapi.update";

  @Autowired private MockMvc mockMvc;

  @Test
  void writeTheSpec() throws Exception {
    assumeTrue(Boolean.getBoolean(UPDATE_PROPERTY), "Run with mvn test -Pupdate-openapi");
    String pretty =
        OpenApiSpec.JSON
            .writerWithDefaultPrettyPrinter()
            .writeValueAsString(OpenApiSpec.live(mockMvc));
    Files.writeString(OpenApiSpec.FILE, pretty.replace("\r\n", "\n") + "\n");
  }
}
