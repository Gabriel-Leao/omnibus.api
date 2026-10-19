package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;

/**
 * Defines the use case for resending a verification code.
 */
public interface SendOtpUseCase {

  /**
   * Resends a verification code to the specified email address.
   *
   * @param email     the customer's email address
   * @param tokenType the type of verification code to resend
   */
  void execute(String email, TokenType tokenType);
}
