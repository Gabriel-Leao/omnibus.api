package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ForbiddenException;

/**
 * Lançada quando o e-mail informado para um colaborador não pertence à empresa.
 *
 * <p>A verificação é feita contra o prefixo configurado de e-mail corporativo, evitando a criação
 * de contas de staff com endereços pessoais.
 */
public class InvalidStaffEmailException extends ForbiddenException {

  /**
   * Cria a exceção com mensagem fixa.
   */
  public InvalidStaffEmailException() {
    super("Employee needs to be a valid staff email address.");
  }
}
