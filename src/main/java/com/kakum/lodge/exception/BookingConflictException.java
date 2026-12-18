package com.kakum.lodge.exception;

import com.kakum.lodge.model.Stay;

/** The cabin is already booked for some of the requested nights. */
public class BookingConflictException extends RuntimeException {

  /** Creates the exception with a message for the client. */
  public BookingConflictException(String message) {
    super(message);
  }

  /** Returns the exception for a cabin already booked for some nights of {@code stay}. */
  public static BookingConflictException nightsTaken(Long cabinId, Stay stay) {
    return new BookingConflictException(
        "Cabin "
            + cabinId
            + " is already booked for some of the nights from "
            + stay.checkIn()
            + " to "
            + stay.checkOut());
  }
}
