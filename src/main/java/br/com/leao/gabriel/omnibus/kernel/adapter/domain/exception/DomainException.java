package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Exceção base para erros de domínio.
 */
public abstract class DomainException extends RuntimeException {

  /**
   * Cria uma exceção de domínio com a mensagem fornecida.
   *
   * @param message mensagem detalhada descrevendo o erro
   */
  protected DomainException(String message) {
    super(message);
  }
}
