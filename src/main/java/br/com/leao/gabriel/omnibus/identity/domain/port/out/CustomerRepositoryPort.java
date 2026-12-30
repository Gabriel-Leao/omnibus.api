package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída para operações de persistência de clientes.
 */
public interface CustomerRepositoryPort {

  /**
   * Salva um cliente.
   */
  Customer save(Customer customer);

  /**
   * Busca um cliente pelo identificador.
   */
  Optional<Customer> findById(UUID id);

  /**
   * Busca um cliente pelo endereço de e-mail.
   */
  Optional<Customer> findByEmail(String email);

  /**
   * Verifica se existe um cliente com o e-mail informado.
   */
  boolean existsByEmail(String email);
}
