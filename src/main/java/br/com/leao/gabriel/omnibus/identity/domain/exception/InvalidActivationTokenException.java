package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.BusinessRuleViolationException;

/**
 * Lançada quando um token de ativação de colaborador não pode ser utilizado.
 *
 * <p>Uma única exceção e mensagem cobrem todas as falhas: token desconhecido, expirado, revogado,
 * já usado ou pertencente a uma conta que não é um colaborador aguardando ativação. Isso impede que
 * o chamador descubra qual condição ocorreu.
 */
public class InvalidActivationTokenException extends BusinessRuleViolationException {

  /**
   * Cria a exceção com mensagem genérica que não revela o motivo da rejeição.
   */
  public InvalidActivationTokenException() {
    super("Invalid or expired activation token");
  }
}
