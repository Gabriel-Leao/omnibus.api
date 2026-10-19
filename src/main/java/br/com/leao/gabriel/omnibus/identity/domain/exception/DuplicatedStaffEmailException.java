package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Thrown when a staff member is registered with an email address that is already in use.
 */
public class DuplicatedStaffEmailException extends ConflictException {

  /**
   * Creates the exception with a fixed message.
   */
  public DuplicatedStaffEmailException() {
    super("An employee with the same email address already exists.");
  }
}
