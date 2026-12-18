package com.kakum.lodge.exception;

/** The cabin is already booked for some of the requested nights. */
public class BookingConflictException extends RuntimeException {

  /** Creates the exception with a message for the client. */
  public BookingConflictException(String message) {
    super(message);
  }
}
