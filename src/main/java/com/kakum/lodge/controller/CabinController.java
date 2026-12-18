package com.kakum.lodge.controller;

import com.kakum.lodge.dto.CabinRequest;
import com.kakum.lodge.dto.CabinResponse;
import com.kakum.lodge.service.CabinService;
import com.kakum.lodge.web.ApiError;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The front desk's cabins. Unchanged apart from its documentation. */
@RestController
@RequestMapping("/api/cabins")
public class CabinController {

  private final CabinService service;

  /** Creates the controller. */
  public CabinController(CabinService service) {
    this.service = service;
  }

  /** Lists the cabins. */
  @GetMapping
  public List<CabinResponse> list() {
    return service.list();
  }

  /** Fetches one cabin. */
  @ApiResponse(responseCode = "200", description = "The cabin")
  @ApiResponse(
      responseCode = "404",
      description = "No such cabin",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/{id}")
  public CabinResponse get(@PathVariable Long id) {
    return service.get(id);
  }

  /** Adds a cabin. */
  @ApiResponse(responseCode = "201", description = "Created; Location holds its URI")
  @ApiResponse(
      responseCode = "400",
      description = "Invalid input",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @PostMapping
  public ResponseEntity<CabinResponse> create(@Valid @RequestBody CabinRequest request) {
    CabinResponse created = service.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  /** Changes a cabin. */
  @ApiResponse(responseCode = "200", description = "The changed cabin")
  @ApiResponse(
      responseCode = "400",
      description = "Invalid input",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "No such cabin",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @PutMapping("/{id}")
  public CabinResponse update(@PathVariable Long id, @Valid @RequestBody CabinRequest request) {
    return service.update(id, request);
  }

  /** Removes a cabin. */
  @ApiResponse(responseCode = "204", description = "Removed")
  @ApiResponse(
      responseCode = "404",
      description = "No such cabin",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    service.delete(id);
    return ResponseEntity.noContent().build();
  }
}
