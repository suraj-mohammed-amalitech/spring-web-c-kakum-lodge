package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingEventResponse;
import com.kakum.lodge.service.BookingHistoryService;
import com.kakum.lodge.web.ApiError;
import com.kakum.lodge.web.FieldLevelErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shows what happened to a booking, so a disputed stay can be reconstructed. */
@RestController
@FieldLevelErrors
@RequestMapping("/api/bookings/{id}/history")
public class BookingHistoryController {

  private final BookingHistoryService service;

  /** Creates the controller. */
  public BookingHistoryController(BookingHistoryService service) {
    this.service = service;
  }

  /** Returns a booking's history, oldest first. */
  @Operation(
      operationId = "getBookingHistory",
      summary = "Everything that happened to a booking, oldest first",
      description =
          "Covers changes made through any endpoint, and still answers after the booking is"
              + " cancelled. The price is left out where none was agreed, such as a booking"
              + " made by the front desk.")
  @ApiResponse(responseCode = "200", description = "The booking's history")
  @ApiResponse(
      responseCode = "400",
      description = "The id is not a number",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "No booking ever had this id",
      content =
          @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiError.class)))
  @GetMapping
  public List<BookingEventResponse> history(@PathVariable Long id) {
    return service.history(id);
  }
}
