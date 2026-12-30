package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Lançada quando um novo código de verificação é solicitado antes do término do cooldown de
 * reenvio.
 */
public class ResendCooldownActiveException extends ConflictException {

  /**
   * Cria a exceção instruindo o chamador a aguardar antes de tentar novamente.
   */
  public ResendCooldownActiveException() {
    super("A code was recently sent; please wait before requesting another");
  }
}
