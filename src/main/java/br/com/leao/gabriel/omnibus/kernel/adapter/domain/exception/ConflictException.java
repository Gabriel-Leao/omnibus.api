package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Base exception for domain conflicts.
 */
public abstract class ConflictException extends DomainException {

  /**
   * Creates the exception with the given message.
   *
   * @param message the detail message describing the error
   */
  protected ConflictException(String message) {
    super(message);
  }
}
