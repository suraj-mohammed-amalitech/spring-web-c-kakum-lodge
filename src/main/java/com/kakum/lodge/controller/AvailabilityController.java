package com.kakum.lodge.controller;

import com.kakum.lodge.dto.AvailableCabinResponse;
import com.kakum.lodge.service.AvailabilityService;
import com.kakum.lodge.web.ApiError;
import com.kakum.lodge.web.FieldLevelErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lets a guest find the cabins that are free for their dates, with prices. */
@RestController
@FieldLevelErrors
@RequestMapping("/api/availability")
public class AvailabilityController {

  /** Without {@code guests}, every cabin is listed. A string, because annotation defaults are. */
  private static final String DEFAULT_MIN_GUESTS = "1";

  private final AvailabilityService service;

  /** Creates the controller. */
  public AvailabilityController(AvailabilityService service) {
    this.service = service;
  }

  /** Returns the cabins free for every night of the stay and big enough for the party. */
  @Operation(
      operationId = "findAvailableCabins",
      summary = "Cabins free for a date range, with the price of the stay",
      description = "Advisory: it does not hold a cabin. An empty list means nothing is free.")
  @ApiResponse(responseCode = "200", description = "The cabins free for every night")
  @ApiResponse(
      responseCode = "400",
      description = "Invalid input; `fields` names each problem",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @GetMapping
  public List<AvailableCabinResponse> search(
      // Required in the contract, but optional to Spring: a missing date is then reported as a
      // field-level 400 together with every other problem, rather than one at a time.
      @Parameter(required = true)
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          @NotNull
          LocalDate checkIn,
      @Parameter(required = true)
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          @NotNull
          LocalDate checkOut,
      @Parameter(description = "Only cabins that sleep at least this many")
          @RequestParam(defaultValue = DEFAULT_MIN_GUESTS)
          @Min(1)
          int guests) {
    return service.search(checkIn, checkOut, guests);
  }
}
