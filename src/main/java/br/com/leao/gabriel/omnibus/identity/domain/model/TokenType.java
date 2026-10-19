package br.com.leao.gabriel.omnibus.identity.domain.model;

import lombok.Getter;

/**
 * Categorises the purpose of a {@link UserToken}.
 */
@Getter
public enum TokenType {
  /**
   * Activates an account.
   *
   * <p>For customers this is the six-digit code typed in after registration. For staff it is the
   * long random token embedded in the activation link.
   */
  ACCOUNT_ACTIVATION("Ative sua conta", "Ative sua conta"),
  /**
   * Authorises a password reset.
   *
   * <p>This is the six-digit code sent to a customer, which is exchanged for a short-lived password
   * reset token.
   */
  PASSWORD_RESET("Redefinição de senha", "Recuperar senha"),
  /**
   * Confirms a new email address.
   *
   * <p>Tokens of this type carry the address being confirmed, and are issued through {@link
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
