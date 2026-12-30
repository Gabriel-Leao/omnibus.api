package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidCredentialsException;

/**
 * Caso de uso para autenticação de um usuário com credenciais de e-mail e senha.
 */
public interface LoginUseCase {

  /**
   * Autentica um usuário e emite um token de acesso em caso de sucesso.
   *
   * @param email       e-mail do usuário
   * @param rawPassword senha em texto claro enviada pelo usuário
   * @return um token de acesso assinado
   * @throws InvalidCredentialsException se a combinação e-mail/senha for inválida ou a conta não
   *                                     estiver apta para login
   */
  String execute(String email, String rawPassword);
}
