package br.com.leao.gabriel.omnibus.identity.domain.exception;

import br.com.leao.gabriel.omnibus.kernel.adapter.domain.exception.NotFoundException;
import java.util.UUID;

/**
 * Lançada quando um cliente referenciado por um contexto já validado (como o subject de um token de
 * redefinição de senha) não é mais encontrado. Não envolve risco de enumeração, pois o chamador já
 * comprovou posse de um token válido emitido para uma conta real.
 */
public class CustomerNotFoundException extends NotFoundException {

  /**
   * Cria a exceção para o identificador de cliente informado.
   *
   * @param customerId identificador que não pôde ser resolvido para um cliente
   */
  public CustomerNotFoundException(UUID customerId) {
    super("Customer not found: " + customerId);
  }
}
