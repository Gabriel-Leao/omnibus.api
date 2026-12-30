package br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception;

/**
 * Exceção base para conflitos de domínio.
 */
public abstract class ConflictException extends DomainException {

  /**
   * Cria a exceção com a mensagem fornecida.
   *
   * @param message mensagem detalhada descrevendo o erro
   */
  protected ConflictException(String message) {
    super(message);
  }
}
