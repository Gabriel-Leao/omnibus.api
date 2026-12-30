package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Confirmação genérica de cadastro, deliberadamente vaga sobre a existência da conta.
 *
 * @param message mensagem genérica de confirmação
 */
@Schema(description = "Generic confirmation for a request that sends an email")
public record CustomerRegistrationResponse(
    @Schema(
            description = "Mensagem genérica, sem revelar a existência da conta",
            example = "If the provided email is valid, further instructions have been sent to it.")
        String message) {

  /**
   * Cria a resposta padrão de cadastro bem-sucedido.
   *
   * @return resposta padrão de confirmação
   */
  public static CustomerRegistrationResponse standard() {
    return new CustomerRegistrationResponse(
        "If the provided email is valid, further instructions have been sent to it.");
  }
}
