package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Representa a resposta de erro retornada pela camada web.
 *
 * @param timestamp   data e hora em que o erro ocorreu
 * @param status      código de status HTTP
 * @param message     mensagem de erro
 * @param traceId     identificador único usado para rastrear a requisição
 * @param fieldErrors erros de validação associados a campos específicos
 */
@JsonInclude(Include.NON_EMPTY)
@Schema(description = "Standardised API error response")
public record ErrorResponseDto(
    @Schema(description = "Error date and time", example = "2026-09-03T15:00:00-03:00")
        OffsetDateTime timestamp,
    @Schema(description = "HTTP status code", example = "400") int status,
    @Schema(description = "Error description", example = "Validation failed") String message,
    @Schema(description = "Identificador para rastreamento", example = "a1b2c3d4") String traceId,
    @Schema(description = "Validation errors associated with fields")
        List<FieldErrorDto> fieldErrors) {

  /**
   * Representa um erro de validação associado a um campo específico.
   *
   * @param field   nome do campo que causou o erro de validação
   * @param message mensagem de erro de validação
   */
  @Schema(description = "Validation error associated with a field")
  public record FieldErrorDto(
      @Schema(description = "Field name", example = "email") String field,
      @Schema(description = "Validation message", example = "Invalid e-mail") String message) {}
}
