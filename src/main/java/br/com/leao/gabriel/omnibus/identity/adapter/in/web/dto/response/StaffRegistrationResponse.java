package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Confirmação retornada após um administrador cadastrar um colaborador.
 *
 * <p>A mensagem informa apenas que um link de ativação foi enviado. Nunca inclui o token em si, que
 * chega ao colaborador exclusivamente por e-mail.
 *
 * @param message mensagem de confirmação
 */
public record StaffRegistrationResponse(
    @Schema(description = "Mensagem genérica", example = "It was send a link to your e-mail")
        String message) {

  /**
   * Cria a resposta padrão de cadastro bem-sucedido.
   *
   * @return resposta padrão de confirmação
   */
  public static StaffRegistrationResponse standard() {
    return new StaffRegistrationResponse("It was send a link to your e-mail");
  }
}
