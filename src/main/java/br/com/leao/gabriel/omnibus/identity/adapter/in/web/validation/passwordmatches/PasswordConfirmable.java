package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches;

/**
 * Define os campos de senha utilizados pelo validador de correspondência de senhas.
 */
public interface PasswordConfirmable {

  /**
   * Retorna o valor da senha.
   */
  String password();

  /**
   * Retorna o valor da confirmação de senha.
   */
  String confirmPassword();
}
