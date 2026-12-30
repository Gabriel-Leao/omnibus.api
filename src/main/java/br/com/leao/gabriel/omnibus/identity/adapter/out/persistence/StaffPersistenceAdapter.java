package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.StaffPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.StaffJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Adapta as operações de persistência de colaboradores ao port de repositório da aplicação.
 */
@Repository
@RequiredArgsConstructor
public class StaffPersistenceAdapter implements StaffRepositoryPort {

  private final StaffJpaRepository jpaRepository;
  private final StaffPersistenceMapper mapper;

  /**
   * Persiste um colaborador e retorna o objeto de domínio persistido.
   */
  @Override
  public Staff save(Staff staff) {
    StaffJpaEntity entity =
        staff.getId() == null
            ? mapper.toEntity(staff)
            : jpaRepository
                .findById(UUID.fromString(staff.getId()))
                .map(existing -> mapper.updateEntity(existing, staff))
                .orElseThrow(() -> new IllegalStateException("Staff not found: " + staff.getId()));
    return mapper.toDomain(jpaRepository.save(entity));
  }

  /**
   * Busca um colaborador pelo identificador.
   */
  @Override
  public Optional<Staff> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    return jpaRepository.findById(id).map(mapper::toDomain);
  }

  /**
   * Busca um colaborador pelo endereço de e-mail.
   */
  @Override
  public Optional<Staff> findByEmail(String email) {
    if (email == null) {
      return Optional.empty();
    }
    return jpaRepository.findByEmail(email).map(mapper::toDomain);
  }

  /**
   * Verifica se existe um colaborador com o e-mail informado.
   */
  @Override
  public boolean existsByEmail(String email) {
    if (email == null) {
      return false;
    }
    return jpaRepository.existsByEmail(email);
  }

  /**
   * Verifica se existe um colaborador com o código de funcionário informado.
   */
  @Override
  public boolean existsByEmployeeCode(String employeeCode) {
    if (employeeCode == null) {
      return false;
    }
    return jpaRepository.existsByEmployeeCode(employeeCode);
  }
}
