package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import java.util.UUID;
import org.mapstruct.Mapper;

/**
 * Maps staff domain objects to and from JPA entities.
 */
@Mapper(componentModel = "spring")
public interface StaffPersistenceMapper {

  /**
   * Maps a staff domain object to its JPA entity.
   */
  default StaffJpaEntity toEntity(Staff staff) {
    StaffJpaEntity entity = new StaffJpaEntity();
    if (staff.getId() != null) {
      entity.setId(UUID.fromString(staff.getId()));
    }
    entity.setName(staff.getName());
    entity.setEmail(staff.getEmail());
    entity.setPasswordHash(staff.getPasswordHash());
    entity.setStatus(staff.getStatus());
    entity.setDeletedAt(staff.getDeletedAt());
    entity.setRole(staff.getRole());
    entity.setEmployeeCode(staff.getEmployeeCode());
    entity.setDepartment(staff.getDepartment());
    entity.setHiredAt(staff.getHiredAt());
    return entity;
  }

  /**
   * Maps a staff JPA entity to its domain object.
   */
  default Staff toDomain(StaffJpaEntity entity) {
    return Staff.reconstruct(
        entity.getId().toString(),
        entity.getName(),
        entity.getEmail(),
        entity.getPasswordHash(),
        entity.getStatus(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getDeletedAt(),
        entity.getRole(),
        entity.getEmployeeCode(),
        entity.getDepartment(),
        entity.getHiredAt());
  }

  /**
   * Copies the mutable state of a staff domain object onto an entity that has already been loaded
   * from the persistence context.
   *
   * <p>Unlike {@link #toEntity(Staff)}, which builds a detached entity from scratch, this method
   * changes the managed instance in place, so Hibernate issues a plain update. It deliberately
   * leaves the identifier and the audit timestamps {@code createdAt} and {@code updatedAt}
   * untouched, so that a copy built without them can never overwrite the stored values with {@code
   * null}. {@code updatedAt} is refreshed by the entity's {@code @PreUpdate} callback.
   *
   * @param entity the managed entity to update
   * @param staff  the domain object holding the new state
   * @return the same entity instance, updated
   */
  default StaffJpaEntity updateEntity(StaffJpaEntity entity, Staff staff) {
    entity.setName(staff.getName());
    entity.setEmail(staff.getEmail());
    entity.setPasswordHash(staff.getPasswordHash());
    entity.setStatus(staff.getStatus());
    entity.setDeletedAt(staff.getDeletedAt());
    entity.setRole(staff.getRole());
    entity.setDepartment(staff.getDepartment());
    entity.setEmployeeCode(staff.getEmployeeCode());
    entity.setHiredAt(staff.getHiredAt());
    return entity;
  }
}
