package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.BusinessRuleViolationException;

/**
 * Thrown when a staff activation token cannot be used.
 *
 * <p>A single exception and message cover every failure: the token is unknown, expired, revoked,
 * already used, or was issued to an account that is not a staff member awaiting activation.
 * Collapsing them prevents a caller from learning which case applied.
 */
public class InvalidActivationTokenException extends BusinessRuleViolationException {

  /**
   * Creates the exception with a generic message that does not reveal why the token was rejected.
   */
  public InvalidActivationTokenException() {
    super("Invalid or expired activation token");
  }
}
