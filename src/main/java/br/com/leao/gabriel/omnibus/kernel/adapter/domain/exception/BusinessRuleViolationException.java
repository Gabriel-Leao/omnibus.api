package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Base exception for domain business rule violations.
 */
public abstract class BusinessRuleViolationException extends DomainException {

  /**
   * Creates the exception with the given message.
   *
   * @param message the detail message describing the error
   */
  protected BusinessRuleViolationException(String message) {
    super(message);
  }
}
