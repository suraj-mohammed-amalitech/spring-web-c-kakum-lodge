package com.kakum.lodge.exception;

/** A cabin or booking the request names does not exist. */
public class NotFoundException extends RuntimeException {

  /** Creates the exception with a message for the client. */
  public NotFoundException(String message) {
    super(message);
  }

  /** Returns the exception for a cabin that does not exist. */
  public static NotFoundException cabin(Long id) {
    return new NotFoundException("Cabin " + id + " not found");
  }

  /** Returns the exception for a booking that does not exist. */
  public static NotFoundException booking(Long id) {
    return new NotFoundException("Booking " + id + " not found");
  }
}
