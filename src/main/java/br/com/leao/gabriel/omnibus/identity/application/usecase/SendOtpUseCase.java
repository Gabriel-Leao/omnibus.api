package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;

/**
 * Define o caso de uso para reenvio de um código de verificação.
 */
public interface SendOtpUseCase {

  /**
   * Reenvia um código de verificação para o endereço de e-mail informado.
   *
   * @param email     endereço de e-mail do cliente
   * @param tokenType tipo do código de verificação a reenviar
   */
  void execute(String email, TokenType tokenType);
}
