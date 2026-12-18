package com.kakum.lodge.web;

import com.kakum.lodge.exception.BadRequestException;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

/**
 * Names the input at fault when a value cannot even be read, such as {@code "checkIn": "tomorrow"}.
 * The front desk's endpoints answer these with Spring's default error body, so this applies only to
 * controllers marked {@link FieldLevelErrors}, leaving that as it was.
 */
@RestControllerAdvice(annotations = FieldLevelErrors.class)
public class NewEndpointsExceptionHandler {

  private static final String WRONG_FORMAT = "has the wrong format";

  private final ErrorResponses errors;

  /** Creates the handler. */
  public NewEndpointsExceptionHandler(ErrorResponses errors) {
    this.errors = errors;
  }

  /** A body that is missing, is not JSON, or has a value of the wrong type: 400. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException ex) {
    String field = fieldAtFault(ex);
    if (field.isEmpty()) {
      return errors.respond(
          HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON", Map.of());
    }
    return wrongFormat(field);
  }

  /** A path or query value of the wrong type, such as a cabin id that is not a number: 400. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ApiError> wrongType(MethodArgumentTypeMismatchException ex) {
    return wrongFormat(ex.getName());
  }

  private String fieldAtFault(HttpMessageNotReadableException ex) {
    if (ex.getCause() instanceof JacksonException json) {
      return json.getPath().stream()
          .map(JacksonException.Reference::getPropertyName)
          .filter(Objects::nonNull)
          .collect(Collectors.joining("."));
    }
    return "";
  }

  private ResponseEntity<ApiError> wrongFormat(String field) {
    return errors.respond(
        HttpStatus.BAD_REQUEST, BadRequestException.INVALID_REQUEST, Map.of(field, WRONG_FORMAT));
  }
}
