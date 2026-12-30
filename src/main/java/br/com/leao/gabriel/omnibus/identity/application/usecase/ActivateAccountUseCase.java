package br.com.leao.gabriel.omnibus.identity.application.usecase;

/**
 * Caso de uso para ativação de uma conta de cliente.
 */
public interface ActivateAccountUseCase {

  /**
   * Ativa uma conta de cliente e retorna um token de acesso.
   *
   * @param email endereço de e-mail do cliente
   * @param code  código de ativação informado
   * @return um token de acesso assinado
   */
  String execute(String email, String code);
}
