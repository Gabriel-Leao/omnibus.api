package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Thrown when login credentials are invalid or the account cannot currently authenticate.
 */
public class InvalidCredentialsException extends ForbiddenException {

  /**
   * Creates the exception with a generic message that does not reveal whether the email address or
   * the password was wrong.
   */
  public InvalidCredentialsException() {
    super("Invalid email or password");
  }
}
