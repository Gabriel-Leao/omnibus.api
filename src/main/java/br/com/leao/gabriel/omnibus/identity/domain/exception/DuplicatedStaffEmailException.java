package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Lançada ao tentar cadastrar um colaborador com um endereço de e-mail já em uso.
 */
public class DuplicatedStaffEmailException extends ConflictException {

  /**
   * Cria a exceção com mensagem fixa.
   */
  public DuplicatedStaffEmailException() {
    super("An employee with the same email address already exists.");
  }
}
