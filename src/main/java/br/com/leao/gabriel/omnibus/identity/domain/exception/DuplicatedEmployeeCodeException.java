package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Thrown when a staff member is registered with an employee code that is already in use.
 */
public class DuplicatedEmployeeCodeException extends ConflictException {

  /**
   * Creates the exception with a fixed message.
   */
  public DuplicatedEmployeeCodeException() {
    super("An employee with the same code already exists");
  }
}
