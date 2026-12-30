package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Exceção base para violações de regras de negócio do domínio.
 */
public abstract class BusinessRuleViolationException extends DomainException {

  /**
   * Cria a exceção com a mensagem fornecida.
   *
   * @param message mensagem detalhada descrevendo o erro
   */
  protected BusinessRuleViolationException(String message) {
    super(message);
  }
}
