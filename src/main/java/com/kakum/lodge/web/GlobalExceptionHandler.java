package com.kakum.lodge.web;

import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns the application's exceptions into error responses with the right status code. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  /** No such cabin or booking: 404. */
  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ApiError> notFound(NotFoundException ex) {
    return ApiError.response(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
  }

  /** Values that break a rule: 400. */
  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ApiError> badRequest(BadRequestException ex) {
    return ApiError.response(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
  }

  /** A request body that fails its constraints: 400, naming each field. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
    Map<String, String> fields = new LinkedHashMap<>();
    ex.getBindingResult()
        .getFieldErrors()
        .forEach(error -> fields.put(error.getField(), error.getDefaultMessage()));
    return ApiError.response(HttpStatus.BAD_REQUEST, ApiError.INVALID_REQUEST, fields);
  }
}
