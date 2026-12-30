package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import java.util.UUID;
import org.mapstruct.Mapper;

/**
 * Mapeia objetos de domínio de colaboradores para entidades JPA e vice-versa.
 */
@Mapper(componentModel = "spring")
public interface StaffPersistenceMapper {

  /**
   * Mapeia um objeto de domínio de colaborador para sua entidade JPA.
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
   * Mapeia uma entidade JPA de colaborador para seu objeto de domínio.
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
   * Copia o estado mutável de um objeto de domínio de colaborador para uma entidade já carregada no
   * contexto de persistência.
   *
   * <p>Diferentemente de {@link #toEntity(Staff)}, que cria uma entidade destacada do zero, este
   * método atualiza a instância gerenciada no lugar para que o Hibernate emita um {@code UPDATE}
   * simples. O identificador e os timestamps de auditoria ({@code createdAt} e {@code updatedAt})
   * são preservados intactos; {@code updatedAt} é renovado pelo callback {@code @PreUpdate}.
   *
   * @param entity entidade gerenciada a ser atualizada
   * @param staff  objeto de domínio contendo o novo estado
   * @return a mesma instância da entidade, atualizada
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
