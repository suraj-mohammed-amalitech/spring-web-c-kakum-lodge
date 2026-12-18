package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Keeps {@code docs/openapi.json} equal to what the running API describes. It only reads the file;
 * after an intended change, regenerate it with {@code mvn test -Pupdate-openapi}.
 */
@SpringBootTest(properties = "springdoc.writer-with-order-by-keys=true")
@AutoConfigureMockMvc
class OpenApiSpecTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void theCommittedSpecMatchesTheApi() throws Exception {
    assertThat(OpenApiSpec.live(mockMvc))
        .isEqualTo(OpenApiSpec.JSON.readTree(Files.readString(OpenApiSpec.FILE)));
  }
}
