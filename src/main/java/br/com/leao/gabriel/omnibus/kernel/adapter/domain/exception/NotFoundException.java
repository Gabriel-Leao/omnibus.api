package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Base exception for resources or entities that cannot be found.
 */
public abstract class NotFoundException extends DomainException {

  /**
   * Creates the exception with the given message.
   *
   * @param message the detail message describing the error
   */
  protected NotFoundException(String message) {
    super(message);
  }
}
