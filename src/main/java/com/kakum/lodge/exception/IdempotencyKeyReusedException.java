package com.kakum.lodge.exception;

/** An idempotency key that already made one booking was sent with a different request. */
public class IdempotencyKeyReusedException extends RuntimeException {

  /** Creates the exception with a message for the client. */
  public IdempotencyKeyReusedException(String message) {
    super(message);
  }
}
