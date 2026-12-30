package br.com.leao.gabriel.omnibus.identity.application.usecase;

/**
 * Caso de uso para verificação de um código de redefinição de senha.
 */
public interface VerifyPasswordResetUseCase {

  /**
   * Verifica um código de redefinição de senha e retorna um token de redefinição.
   *
   * @param email endereço de e-mail do cliente
   * @param code  código de verificação informado
   * @return um token de redefinição de senha
   */
  String execute(String email, String code);
}
