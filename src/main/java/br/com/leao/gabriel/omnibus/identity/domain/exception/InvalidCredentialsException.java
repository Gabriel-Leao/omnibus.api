package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Lançada quando as credenciais de login são inválidas ou a conta não pode autenticar no momento.
 */
public class InvalidCredentialsException extends ForbiddenException {

  /**
   * Cria a exceção com mensagem genérica que não revela se o e-mail ou a senha estavam incorretos.
   */
  public InvalidCredentialsException() {
    super("Invalid email or password");
  }
}
