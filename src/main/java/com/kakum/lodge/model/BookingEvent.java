package com.kakum.lodge.model;

import java.time.Instant;

/**
 * One entry in a booking's history.
 *
 * @param type what happened
 * @param at when it happened
 * @param booking the booking after the event or, for a cancellation, as it was when cancelled
 */
public record BookingEvent(Type type, Instant at, Booking booking) {

  /** What can happen to a booking. */
  public enum Type {
    CREATED,
    CHANGED,
    CANCELLED
  }
}
