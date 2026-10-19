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
 * Adapts staff persistence operations to the application's staff repository port.
 */
@Repository
@RequiredArgsConstructor
public class StaffPersistenceAdapter implements StaffRepositoryPort {

  private final StaffJpaRepository jpaRepository;
  private final StaffPersistenceMapper mapper;

  /**
   * Persists a staff member and returns the persisted domain object.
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
   * Finds a staff member by its identifier.
   */
  @Override
  public Optional<Staff> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    return jpaRepository.findById(id).map(mapper::toDomain);
  }

  /**
   * Finds a staff member by email address.
   */
  @Override
  public Optional<Staff> findByEmail(String email) {
    if (email == null) {
      return Optional.empty();
    }
    return jpaRepository.findByEmail(email).map(mapper::toDomain);
  }

  /**
   * Checks whether a staff member exists with the given email.
   */
  @Override
  public boolean existsByEmail(String email) {
    if (email == null) {
      return false;
    }
    return jpaRepository.existsByEmail(email);
  }

  /**
   * Checks whether a staff member exists with the given employee code.
   */
  @Override
  public boolean existsByEmployeeCode(String employeeCode) {
    if (employeeCode == null) {
      return false;
    }
    return jpaRepository.existsByEmployeeCode(employeeCode);
  }
}
