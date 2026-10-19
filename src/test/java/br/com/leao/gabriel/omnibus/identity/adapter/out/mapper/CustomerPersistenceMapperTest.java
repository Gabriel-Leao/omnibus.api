package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.customer;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.CustomerJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CustomerPersistenceMapperTest {

  private final CustomerPersistenceMapper mapper = new CustomerPersistenceMapper() {};

  @Test
  @DisplayName("Should copy every customer field to the entity")
  void shouldMapDomainToEntity() {
    // given
    Customer customer = IdentityFixtures.activeCustomer();

    // when
    CustomerJpaEntity entity = mapper.toEntity(customer);

    // then
    assertThat(entity.getId()).isEqualTo(UUID.fromString(CUSTOMER_ID));
    assertThat(entity.getName()).isEqualTo(customer.getName());
    assertThat(entity.getEmail()).isEqualTo(customer.getEmail());
    assertThat(entity.getPasswordHash()).isEqualTo(customer.getPasswordHash());
    assertThat(entity.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(entity.getCreatedAt()).isEqualTo(customer.getCreatedAt());
    assertThat(entity.getUpdatedAt()).isEqualTo(customer.getUpdatedAt());
    assertThat(entity.getDeletedAt()).isNull();
    assertThat(entity.getBirthDate()).isEqualTo(customer.getBirthDate());
    assertThat(entity.getPhotoUrl()).isEqualTo(customer.getPhotoUrl());
  }

  @Test
  @DisplayName("Should leave the id empty for a customer that was never persisted")
  void shouldLeaveIdEmptyForNewCustomer() {
    // given
    Customer newCustomer =
        Customer.register("Maria", "maria@example.com", "hash", IdentityFixtures.BIRTH_DATE, null);

    // when
    CustomerJpaEntity entity = mapper.toEntity(newCustomer);

    // then
    assertThat(entity.getId()).isNull();
    assertThat(entity.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should rebuild the same customer from its entity, whatever its status")
  @EnumSource(UserStatus.class)
  void shouldRoundTripCustomer(UserStatus status) {
    // given
    Customer original = customer(status);

    // when
    Customer rebuilt = mapper.toDomain(mapper.toEntity(original));

    // then
    assertThat(rebuilt.getId()).isEqualTo(original.getId());
    assertThat(rebuilt.getEmail()).isEqualTo(original.getEmail());
    assertThat(rebuilt.getStatus()).isEqualTo(status);
    assertThat(rebuilt.getDeletedAt()).isEqualTo(original.getDeletedAt());
    assertThat(rebuilt.getBirthDate()).isEqualTo(original.getBirthDate());
    assertThat(rebuilt.getPhotoUrl()).isEqualTo(original.getPhotoUrl());
    assertThat(rebuilt.getCreatedAt()).isEqualTo(original.getCreatedAt());
  }
}
