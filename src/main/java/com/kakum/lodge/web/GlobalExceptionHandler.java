package com.kakum.lodge.web;

import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.IdempotencyKeyReusedException;
import com.kakum.lodge.exception.NotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** Turns the application's exceptions into error responses with the right status code. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private final ErrorResponses errors;

  /** Creates the handler. */
  public GlobalExceptionHandler(ErrorResponses errors) {
    this.errors = errors;
  }

  /** No such cabin or booking: 404. */
  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ApiError> notFound(NotFoundException ex) {
    return errors.respond(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
  }

  /** Values that break a rule: 400. */
  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ApiError> badRequest(BadRequestException ex) {
    return errors.respond(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getFields());
  }

  /** The request is valid, but the cabin's current bookings rule it out: 409. */
  @ExceptionHandler(BookingConflictException.class)
  public ResponseEntity<ApiError> conflict(BookingConflictException ex) {
    return errors.respond(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
  }

  /** A client bug, not a taken cabin, so 422 rather than 409. */
  @ExceptionHandler(IdempotencyKeyReusedException.class)
  public ResponseEntity<ApiError> keyReused(IdempotencyKeyReusedException ex) {
    return errors.respond(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), Map.of());
  }

  /** A request body that fails its constraints: 400, naming each field. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
    Map<String, String> fields = new LinkedHashMap<>();
    ex.getBindingResult()
        .getFieldErrors()
        .forEach(error -> fields.put(error.getField(), error.getDefaultMessage()));
    return errors.respond(HttpStatus.BAD_REQUEST, BadRequestException.INVALID_REQUEST, fields);
  }

  /**
   * Raised instead of the one above when a header or query parameter has constraints of its own:
   * 400, naming each header, parameter and body field at fault.
   */
  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ApiError> invalidParameters(HandlerMethodValidationException ex) {
    Map<String, String> fields = new LinkedHashMap<>();
    ex.getParameterValidationResults().forEach(result -> fields.putAll(problemsIn(result)));
    return errors.respond(HttpStatus.BAD_REQUEST, BadRequestException.INVALID_REQUEST, fields);
  }

  private Map<String, String> problemsIn(ParameterValidationResult result) {
    Map<String, String> problems = new LinkedHashMap<>();
    if (result instanceof ParameterErrors body) {
      body.getFieldErrors()
          .forEach(error -> problems.put(error.getField(), error.getDefaultMessage()));
    } else {
      String name = nameOf(result.getMethodParameter());
      result.getResolvableErrors().forEach(error -> problems.put(name, error.getDefaultMessage()));
    }
    return problems;
  }

  private String nameOf(MethodParameter parameter) {
    RequestHeader header = parameter.getParameterAnnotation(RequestHeader.class);
    return header != null ? header.name() : parameter.getParameterName();
  }
}
