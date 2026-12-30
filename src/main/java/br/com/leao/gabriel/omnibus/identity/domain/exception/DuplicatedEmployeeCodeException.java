package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.ConflictException;

/**
 * Lançada ao tentar cadastrar um colaborador com um código de funcionário já em uso.
 */
public class DuplicatedEmployeeCodeException extends ConflictException {

  /**
   * Cria a exceção com mensagem fixa.
   */
  public DuplicatedEmployeeCodeException() {
    super("An employee with the same code already exists");
  }
}
