package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.BusinessRuleViolationException;
import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;
import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;
import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.NotFoundException;
import br.com.leao.gabriel.omnibus.kernel.adapter.in.web.filter.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Trata exceções lançadas pela camada web e as converte em respostas HTTP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /**
   * Trata erros de validação lançados na validação de argumentos da requisição.
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponseDto> handleValidation(
      MethodArgumentNotValidException ex, HttpServletRequest request) {

    List<ErrorResponseDto.FieldErrorDto> fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new ErrorResponseDto.FieldErrorDto(fe.getField(), fe.getDefaultMessage()))
            .toList();

    log.warn("Validation failed on {}: {}", request.getRequestURI(), fieldErrors);

    return build(HttpStatus.BAD_REQUEST, "Validation failed", fieldErrors);
  }

  /**
   * Trata requisições com corpo JSON malformado.
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponseDto> handleMalformedJson(HttpServletRequest request) {

    log.warn("Malformed request body on {}", request.getRequestURI());

    return build(HttpStatus.BAD_REQUEST, "Malformed request body", List.of());
  }

  /**
   * Trata exceções de domínio de recurso não encontrado.
   */
  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ErrorResponseDto> handleNotFound(
      NotFoundException ex, HttpServletRequest request) {

    log.warn("Not found on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
  }

  /**
   * Trata exceções de conflito de domínio.
   */
  @ExceptionHandler(ConflictException.class)
  public ResponseEntity<ErrorResponseDto> handleConflict(
      ConflictException ex, HttpServletRequest request) {

    log.warn("Conflict on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.CONFLICT, ex.getMessage(), List.of());
  }

  /**
   * Trata exceções de domínio de operação proibida.
   */
  @ExceptionHandler(ForbiddenException.class)
  public ResponseEntity<ErrorResponseDto> handleForbidden(
      ForbiddenException ex, HttpServletRequest request) {

    log.warn("Forbidden on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.FORBIDDEN, ex.getMessage(), List.of());
  }

  /**
   * Trata exceções de violação de regra de negócio.
   */
  @ExceptionHandler(BusinessRuleViolationException.class)
  public ResponseEntity<ErrorResponseDto> handleBusinessRule(
      BusinessRuleViolationException ex, HttpServletRequest request) {

    log.warn("Business rule violated on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
  }

  /**
   * Trata violações de restrições do banco de dados (ex.: corridas em índice único) como rede de
   * segurança para casos que passem pelas travas/validações da aplicação.
   */
  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ErrorResponseDto> handleDataIntegrityViolation(
      DataIntegrityViolationException ex, HttpServletRequest request) {

    log.warn("Data integrity violation on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.CONFLICT, "Request already in progress; please try again", List.of());
  }

  /**
   * Trata exceções de argumento inválido.
   */
  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponseDto> handleIllegalArgument(
      IllegalArgumentException ex, HttpServletRequest request) {

    log.warn("Illegal argument on {}: {}", request.getRequestURI(), ex.getMessage());

    return build(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
  }

  /**
   * Trata exceções inesperadas.
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponseDto> handleUnexpected(
      Exception ex, HttpServletRequest request) {

    log.error("Unexpected error on {}", request.getRequestURI(), ex);

    return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", List.of());
  }

  private ResponseEntity<ErrorResponseDto> build(
      HttpStatus status, String message, List<ErrorResponseDto.FieldErrorDto> fieldErrors) {

    String traceId = MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY);

    ErrorResponseDto body =
        new ErrorResponseDto(OffsetDateTime.now(), status.value(), message, traceId, fieldErrors);

    return ResponseEntity.status(status).body(body);
  }
}
