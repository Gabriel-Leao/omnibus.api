package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.CustomerJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * Mapeia objetos de domínio de clientes para entidades JPA e vice-versa.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CustomerPersistenceMapper {

  /**
   * Mapeia um objeto de domínio de cliente para sua entidade JPA.
   */
  default CustomerJpaEntity toEntity(Customer customer) {
    CustomerJpaEntity entity = new CustomerJpaEntity();

    if (customer.getId() != null) {
      entity.setId(java.util.UUID.fromString(customer.getId()));
    }

    entity.setName(customer.getName());
    entity.setEmail(customer.getEmail());
    entity.setPasswordHash(customer.getPasswordHash());
    entity.setStatus(customer.getStatus());
    entity.setCreatedAt(customer.getCreatedAt());
    entity.setUpdatedAt(customer.getUpdatedAt());
    entity.setDeletedAt(customer.getDeletedAt());
    entity.setBirthDate(customer.getBirthDate());
    entity.setPhotoUrl(customer.getPhotoUrl());

    return entity;
  }

  /**
   * Mapeia uma entidade JPA de cliente para seu objeto de domínio.
   */
  default Customer toDomain(CustomerJpaEntity entity) {
    return Customer.reconstruct(
        entity.getId().toString(),
        entity.getName(),
        entity.getEmail(),
        entity.getPasswordHash(),
        entity.getStatus(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getDeletedAt(),
        entity.getBirthDate(),
        entity.getPhotoUrl());
  }
}
