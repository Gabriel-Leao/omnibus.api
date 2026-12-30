package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Lançada quando um usuário solicita mais códigos de verificação do que o permitido em 24 horas.
 */
public class DailyTokenLimitExceededException extends ConflictException {

  /**
   * Cria a exceção com mensagem genérica, sem revelar o limite configurado.
   */
  public DailyTokenLimitExceededException() {
    super("Too many verification codes requested; try again later");
  }
}
