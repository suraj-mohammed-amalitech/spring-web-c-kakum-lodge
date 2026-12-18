package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.service.BookingResult;
import com.kakum.lodge.service.GuestBookingService;
import com.kakum.lodge.web.ApiError;
import com.kakum.lodge.web.FieldLevelErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Lets a guest book a cabin, safely when the client retries. */
@RestController
@FieldLevelErrors
@RequestMapping("/api/cabins/{cabinId}/bookings")
public class CabinBookingController {

  /** The header that marks requests as retries of one another. */
  public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

  /** The header that marks a response as a repeat of an earlier one. */
  public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

  /** At least 16 characters, because every client shares one key space. */
  private static final String KEY_PATTERN = "^[A-Za-z0-9_-]{16,128}$";

  private static final String KEY_RULE = "must be 16 to 128 letters, digits, '-' or '_'";

  private final GuestBookingService service;

  /** Creates the controller. */
  public CabinBookingController(GuestBookingService service) {
    this.service = service;
  }

  /** Books a cabin, at most once per idempotency key. */
  @Operation(
      operationId = "bookCabin",
      summary = "Book a cabin, safely under retry",
      description =
          "Send the same Idempotency-Key on every retry of one booking. The cabin is booked at"
              + " most once per key; a retry gets the original 201 again. A refused request"
              + " (4xx) does not use up the key.")
  @ApiResponse(
      responseCode = "201",
      description = "Booked, or the original answer repeated for a retry",
      headers = {
        @Header(
            name = "Location",
            description = "URI of the booking",
            required = true,
            schema = @Schema(type = "string", format = "uri")),
        @Header(
            name = IDEMPOTENT_REPLAYED,
            description = "Present, and true, only when this repeats an earlier answer",
            schema = @Schema(type = "boolean"))
      })
  @ApiResponse(
      responseCode = "400",
      description = "Invalid input; `fields` names each problem",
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
  @ApiResponse(
      responseCode = "409",
      description = "The cabin is already booked for some of those nights",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "422",
      description = "The Idempotency-Key was already used for a different booking",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @PostMapping
  public ResponseEntity<BookingResponse> book(
      @PathVariable Long cabinId,
      // Optional to Spring, so a missing key is reported together with any invalid fields.
      @Parameter(
              required = true,
              description = "Unique to one booking, the same on every retry of it. Use a UUID.",
              example = "example-booking-attempt")
          @RequestHeader(name = IDEMPOTENCY_KEY, required = false)
          @NotNull(message = "is required")
          @Pattern(regexp = KEY_PATTERN, message = KEY_RULE)
          String idempotencyKey,
      @Valid @RequestBody GuestBookingRequest request) {
    BookingResult result = service.book(idempotencyKey, cabinId, request);
    ResponseEntity.BodyBuilder response = ResponseEntity.created(locationOf(result.booking()));
    return switch (result) {
      case BookingResult.Created created -> response.body(created.booking());
      case BookingResult.Replayed replayed ->
          response.header(IDEMPOTENT_REPLAYED, "true").body(replayed.booking());
    };
  }

  private URI locationOf(BookingResponse booking) {
    return ServletUriComponentsBuilder.fromCurrentContextPath()
        .path("/api/bookings/{id}")
        .buildAndExpand(booking.id())
        .toUri();
  }
}
