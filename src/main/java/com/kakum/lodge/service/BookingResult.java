package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingResponse;

/** What a guest booking request did: made a booking, or repeated the answer to a retry. */
public sealed interface BookingResult {

  /** Returns the booking the request made, or made the first time it was sent. */
  BookingResponse booking();

  /**
   * A new booking was made.
   *
   * @param booking the new booking
   */
  record Created(BookingResponse booking) implements BookingResult {}

  /**
   * Nothing was created: this repeats the answer to an earlier request with the same key.
   *
   * @param booking the booking as the earlier request created it
   */
  record Replayed(BookingResponse booking) implements BookingResult {}
}
