package com.kakum.lodge.exception;

import java.util.Map;

/** The request is well formed but its values break a rule, such as check-out before check-in. */
public class BadRequestException extends RuntimeException {

  /** The message used when the fields at fault are listed one by one. */
  public static final String INVALID_REQUEST = "Invalid request";

  private final transient Map<String, String> fields;

  /** Creates the exception for a problem with no single field to blame. */
  public BadRequestException(String message) {
    this(message, Map.of());
  }

  /** Creates the exception naming each field at fault and what is wrong with it. */
  public BadRequestException(String message, Map<String, String> fields) {
    super(message);
    this.fields = Map.copyOf(fields);
  }

  /** Returns each field at fault, with what is wrong with it. */
  public Map<String, String> getFields() {
    return fields;
  }
}
