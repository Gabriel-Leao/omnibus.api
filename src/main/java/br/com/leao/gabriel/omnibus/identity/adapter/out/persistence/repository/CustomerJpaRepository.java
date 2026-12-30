package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.CustomerJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório Spring Data para persistência de clientes.
 */
public interface CustomerJpaRepository extends JpaRepository<CustomerJpaEntity, UUID> {

  /**
   * Busca uma entidade de cliente pelo endereço de e-mail.
   */
  Optional<CustomerJpaEntity> findByEmail(String email);

  /**
   * Verifica se existe uma entidade de cliente com o e-mail informado.
   */
  boolean existsByEmail(String email);
}
