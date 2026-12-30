package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Exceção base para recursos ou entidades não encontrados.
 */
public abstract class NotFoundException extends DomainException {

  /**
   * Cria a exceção com a mensagem fornecida.
   *
   * @param message mensagem detalhada descrevendo o erro
   */
  protected NotFoundException(String message) {
    super(message);
  }
}
