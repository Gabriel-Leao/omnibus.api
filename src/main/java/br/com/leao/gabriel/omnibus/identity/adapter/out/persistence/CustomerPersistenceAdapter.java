package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.CustomerPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.CustomerJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.CustomerJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Adapta as operações de persistência de clientes ao port de repositório da aplicação.
 */
@Component
@RequiredArgsConstructor
public class CustomerPersistenceAdapter implements CustomerRepositoryPort {

  private final CustomerJpaRepository jpaRepository;
  private final CustomerPersistenceMapper mapper;

  /**
   * Persiste um cliente e retorna o objeto de domínio persistido.
   */
  @Override
  public Customer save(Customer customer) {
    CustomerJpaEntity entity = mapper.toEntity(customer);
    CustomerJpaEntity saved = jpaRepository.save(entity);
    return mapper.toDomain(saved);
  }

  /**
   * Busca um cliente pelo identificador.
   */
  @Override
  public Optional<Customer> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    return jpaRepository.findById(id).map(mapper::toDomain);
  }

  /**
   * Busca um cliente pelo endereço de e-mail.
   */
  @Override
  public Optional<Customer> findByEmail(String email) {
    if (email == null) {
      return Optional.empty();
    }
    return jpaRepository.findByEmail(email).map(mapper::toDomain);
  }

  /**
   * Verifica se existe um cliente com o e-mail informado.
   */
  @Override
  public boolean existsByEmail(String email) {
    if (email == null) {
      return false;
    }
    return jpaRepository.existsByEmail(email);
  }
}
