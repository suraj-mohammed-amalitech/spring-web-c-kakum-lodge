package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.service.BookingService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The front desk's bookings. Unchanged apart from its documentation. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

  private final BookingService service;

  /** Creates the controller. */
  public BookingController(BookingService service) {
    this.service = service;
  }

  /** Lists the bookings, optionally only those of one cabin. */
  @GetMapping
  public List<BookingResponse> list(@RequestParam(required = false) Long cabinId) {
    return cabinId == null ? service.listAll() : service.listForCabin(cabinId);
  }

  /** Fetches one booking. */
  @ApiResponse(responseCode = "200", description = "The booking")
  @ApiResponse(
      responseCode = "404",
      description = "No such booking",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/{id}")
  public BookingResponse get(@PathVariable Long id) {
    return service.get(id);
  }

  /** Makes a booking. Overlapping dates are accepted here, as the front desk relies on. */
  @ApiResponse(responseCode = "201", description = "Created; Location holds its URI")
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
  @PostMapping
  public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
    BookingResponse created = service.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  /** Changes a booking. */
  @ApiResponse(responseCode = "200", description = "The changed booking")
  @ApiResponse(
      responseCode = "400",
      description = "Invalid input",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "No such booking or cabin",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @PutMapping("/{id}")
  public BookingResponse update(@PathVariable Long id, @Valid @RequestBody BookingRequest request) {
    return service.update(id, request);
  }

  /** Cancels a booking. Its history is kept. */
  @ApiResponse(responseCode = "204", description = "Cancelled")
  @ApiResponse(
      responseCode = "404",
      description = "No such booking",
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
