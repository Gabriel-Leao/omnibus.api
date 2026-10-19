package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Base exception for domain-level errors.
 */
public abstract class DomainException extends RuntimeException {

  /**
   * Creates a domain exception with the given message.
   *
   * @param message the detail message describing the error
   */
  protected DomainException(String message) {
    super(message);
  }
}
