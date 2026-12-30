package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Lançada quando o número máximo de tentativas de verificação para um token é excedido.
 */
public class VerificationAttemptsExceededException extends ForbiddenException {

  /**
   * Cria a exceção instruindo o usuário a solicitar um novo código.
   */
  public VerificationAttemptsExceededException() {
    super("Maximum verification attempts exceeded; request a new code");
  }
}
