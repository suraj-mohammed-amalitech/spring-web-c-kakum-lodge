package com.kakum.lodge.web;

import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/**
 * Builds every error response, stamped by the application's clock, and logs it, so refused requests
 * are visible to operations. Only the status, message and the names of the fields at fault are
 * logged, never the values a guest sent.
 */
@Component
public class ErrorResponses {

  private static final Logger LOG = LoggerFactory.getLogger(ErrorResponses.class);

  private final Clock clock;

  /** Creates the builder. */
  public ErrorResponses(Clock clock) {
    this.clock = clock;
  }

  /** Returns an error response with this status, message and fields at fault. */
  public ResponseEntity<ApiError> respond(
      HttpStatus status, String message, Map<String, String> fields) {
    LOG.warn("Refused with {}: {} {}", status.value(), message, fields.keySet());
    return ResponseEntity.status(status)
        .body(
            new ApiError(
                clock.instant(), status.value(), status.getReasonPhrase(), message, fields));
  }
}
