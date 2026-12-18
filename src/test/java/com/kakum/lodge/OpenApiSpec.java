package com.kakum.lodge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.file.Path;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Where the committed OpenAPI spec lives, and how to read the one the running API serves. */
final class OpenApiSpec {

  static final Path FILE = Path.of("docs", "openapi.json");
  static final JsonMapper JSON = JsonMapper.builder().build();

  private OpenApiSpec() {}

  /** Returns the spec the running API serves. */
  static JsonNode live(MockMvc mockMvc) throws Exception {
    return JSON.readTree(
        mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString());
  }
}
