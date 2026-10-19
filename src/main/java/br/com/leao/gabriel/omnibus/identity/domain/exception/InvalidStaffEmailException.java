package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Thrown when the email address given for a staff member does not belong to the company.
 *
 * <p>The check is made against the configured staff email prefix, so that staff accounts cannot be
 * created with personal addresses.
 */
public class InvalidStaffEmailException extends ForbiddenException {

  /**
   * Creates the exception with a fixed message.
   */
  public InvalidStaffEmailException() {
    super("Employee needs to be a valid staff email address.");
  }
}
