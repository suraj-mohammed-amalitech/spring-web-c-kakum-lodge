package com.kakum.lodge;

import java.nio.file.Files;
import java.util.Set;
import java.util.TreeSet;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;

/**
 * Keeps {@code docs/openapi.json} equal to what the running API describes. It only reads the file;
 * after an intended change, regenerate it with {@code mvn test -Pupdate-openapi}.
 *
 * <p>Each path and each schema is compared on its own, so a failure names every endpoint or schema
 * that differs instead of showing one diff of the whole document.
 */
@SpringBootTest(properties = "springdoc.writer-with-order-by-keys=true")
@AutoConfigureMockMvc
class OpenApiSpecTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void theCommittedSpecMatchesTheApi() throws Exception {
    JsonNode live = OpenApiSpec.live(mockMvc);
    JsonNode committed = OpenApiSpec.JSON.readTree(Files.readString(OpenApiSpec.FILE));

    SoftAssertions softly = new SoftAssertions();
    compareEach(softly, "path", live.path("paths"), committed.path("paths"));
    compareEach(
        softly,
        "schema",
        live.path("components").path("schemas"),
        committed.path("components").path("schemas"));
    softly.assertThat(live).as("the rest of the spec").isEqualTo(committed);
    softly.assertAll();
  }

  private static void compareEach(
      SoftAssertions softly, String kind, JsonNode live, JsonNode committed) {
    Set<String> names = new TreeSet<>(live.propertyNames());
    names.addAll(committed.propertyNames());
    names.forEach(
        name ->
            softly
                .assertThat(live.get(name))
                .as("%s %s", kind, name)
                .isEqualTo(committed.get(name)));
  }
}
