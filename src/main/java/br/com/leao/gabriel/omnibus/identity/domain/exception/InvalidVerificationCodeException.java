package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Lançada quando o código de verificação informado não confere, expirou ou já foi consumido.
 * Deliberadamente genérica para não revelar qual condição falhou.
 */
public class InvalidVerificationCodeException extends ForbiddenException {

  /**
   * Cria a exceção com mensagem genérica e não reveladora.
   */
  public InvalidVerificationCodeException() {
    super("Invalid or expired verification code");
  }
}
