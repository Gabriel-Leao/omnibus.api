package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Base exception for forbidden domain operations.
 */
public abstract class ForbiddenException extends DomainException {

  /**
   * Creates the exception with the given message.
   *
   * @param message the detail message describing the error
   */
  protected ForbiddenException(String message) {
    super(message);
  }
}
