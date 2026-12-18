package com.kakum.lodge.dto;

import com.kakum.lodge.model.BookingEvent;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * One entry in a booking's history.
 *
 * @param event what happened
 * @param at when it happened
 * @param booking the booking after the event or, for a cancellation, as it was when cancelled
 */
public record BookingEventResponse(
    @Schema(allowableValues = {"CREATED", "CHANGED", "CANCELLED"}) String event,
    Instant at,
    GuestBookingResponse booking) {

  /** Returns the response for a history event. */
  public static BookingEventResponse from(BookingEvent event) {
    return new BookingEventResponse(
        event.type().name(), event.at(), GuestBookingResponse.from(event.booking()));
  }
}
