package br.com.leao.gabriel.omnibus.identity.domain.model;

import lombok.Getter;

/**
 * Categoriza a finalidade de um {@link UserToken}.
 */
@Getter
public enum TokenType {
  /**
   * Ativa uma conta.
   *
   * <p>Para clientes, é o código de seis dígitos digitado após o cadastro. Para colaboradores, é o
   * token aleatório longo embutido no link de ativação.
   */
  ACCOUNT_ACTIVATION("Ative sua conta", "Ative sua conta"),
  /**
   * Autoriza uma redefinição de senha.
   *
   * <p>É o código de seis dígitos enviado ao cliente, posteriormente trocado por um token
   * temporário de redefinição de senha.
   */
  PASSWORD_RESET("Redefinição de senha", "Recuperar senha"),
  /**
   * Confirma um novo endereço de e-mail.
   *
   * <p>Tokens desse tipo carregam o endereço sendo confirmado e são emitidos por {@link
   * UserToken#issueForEmailChange(String, String, String, java.time.Instant)}.
   */
  EMAIL_CHANGE("Alteração de e-mail", "Confirmar novo e-mail");

  private final String emailSubject;
  private final String emailTag;

  TokenType(String emailSubject, String emailTag) {
    this.emailSubject = emailSubject;
    this.emailTag = emailTag;
  }
}
