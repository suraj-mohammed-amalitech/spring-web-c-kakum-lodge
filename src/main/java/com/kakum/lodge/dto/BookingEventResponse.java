package com.kakum.lodge.dto;

import com.kakum.lodge.model.BookingEvent;
import java.time.Instant;

/**
 * One entry in a booking's history.
 *
 * @param event what happened
 * @param at when it happened
 * @param booking the booking after the event or, for a cancellation, as it was when cancelled
 */
public record BookingEventResponse(BookingEvent.Type event, Instant at, BookingResponse booking) {

  /** Returns the response for a history event. */
  public static BookingEventResponse from(BookingEvent event) {
    return new BookingEventResponse(
        event.type(), event.at(), BookingResponse.from(event.booking()));
  }
}
