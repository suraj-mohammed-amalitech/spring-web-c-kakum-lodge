package com.kakum.lodge.web;

import java.time.Instant;
import java.util.Map;

/**
 * The body of every error response. Its shape is the one the front desk already handles.
 *
 * @param timestamp when the error happened
 * @param status the HTTP status code
 * @param error the HTTP reason phrase
 * @param message what went wrong
 * @param fields each input at fault, with what is wrong with it; empty if no single input is
 */
public record ApiError(
    Instant timestamp, int status, String error, String message, Map<String, String> fields) {

  /** The message used when {@code fields} lists the problems. */
  public static final String INVALID_REQUEST = "Invalid request";
}
