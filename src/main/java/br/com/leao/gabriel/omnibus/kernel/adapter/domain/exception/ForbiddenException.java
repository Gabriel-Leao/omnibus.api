package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Exceção base para operações de domínio proibidas.
 */
public abstract class ForbiddenException extends DomainException {

  /**
   * Cria a exceção com a mensagem fornecida.
   *
   * @param message mensagem detalhada descrevendo o erro
   */
  protected ForbiddenException(String message) {
    super(message);
  }
}
