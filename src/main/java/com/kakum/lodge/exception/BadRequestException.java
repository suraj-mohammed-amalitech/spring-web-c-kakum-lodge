package com.kakum.lodge.exception;

/** The request is well formed but its values break a rule, such as check-out before check-in. */
public class BadRequestException extends RuntimeException {

  /** Creates the exception with a message for the client. */
  public BadRequestException(String message) {
    super(message);
  }
}
