package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.CustomerPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.CustomerJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.CustomerJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerPersistenceAdapterTest {

  private final CustomerPersistenceMapper mapper = new CustomerPersistenceMapper() {};
  @Mock private CustomerJpaRepository jpaRepository;
  private CustomerPersistenceAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new CustomerPersistenceAdapter(jpaRepository, mapper);
  }

  @Test
  @DisplayName("Should persist the customer and return what the database stored")
  void shouldSaveAndReturnPersistedCustomer() {
    // given
    when(jpaRepository.save(any(CustomerJpaEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    Customer activated = IdentityFixtures.pendingCustomer().activate();

    // when
    Customer saved = adapter.save(activated);

    // then
    ArgumentCaptor<CustomerJpaEntity> entity = ArgumentCaptor.forClass(CustomerJpaEntity.class);
    verify(jpaRepository).save(entity.capture());
    assertThat(entity.getValue().getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(saved.getId()).isEqualTo(CUSTOMER_ID);
    assertThat(saved.getStatus()).isEqualTo(UserStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should find a customer by id")
  void shouldFindById() {
    // given
    UUID id = UUID.fromString(CUSTOMER_ID);
    when(jpaRepository.findById(id)).thenReturn(Optional.of(entityOfActiveCustomer()));

    // when
    Optional<Customer> found = adapter.findById(id);

    // then
    assertThat(found).isPresent();
    assertThat(found.get().getEmail()).isEqualTo(CUSTOMER_EMAIL);
  }

  @Test
  @DisplayName("Should find a customer by email")
  void shouldFindByEmail() {
    // given
    when(jpaRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(entityOfActiveCustomer()));

    // when
    Optional<Customer> found = adapter.findByEmail(CUSTOMER_EMAIL);

    // then
    assertThat(found).isPresent();
    assertThat(found.get().getId()).isEqualTo(CUSTOMER_ID);
  }

  @Test
  @DisplayName("Should answer empty when the customer does not exist")
  void shouldAnswerEmptyWhenNotFound() {
    // given
    when(jpaRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

    // then
    assertThat(adapter.findByEmail("nobody@example.com")).isEmpty();
  }

  @Test
  @DisplayName("Should delegate the existence check by email")
  void shouldCheckExistenceByEmail() {
    // given
    when(jpaRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(true);

    // then
    assertThat(adapter.existsByEmail(CUSTOMER_EMAIL)).isTrue();
  }

  @Test
  @DisplayName("Should not query the database for null arguments")
  void shouldNotQueryForNullArguments() {
    // then
    assertThat(adapter.findById(null)).isEmpty();
    assertThat(adapter.findByEmail(null)).isEmpty();
    assertThat(adapter.existsByEmail(null)).isFalse();
    verifyNoInteractions(jpaRepository);
  }

  private CustomerJpaEntity entityOfActiveCustomer() {
    CustomerJpaEntity entity = mapper.toEntity(IdentityFixtures.activeCustomer());
    entity.setCreatedAt(IdentityFixtures.activeCustomer().getCreatedAt());
    entity.setUpdatedAt(IdentityFixtures.activeCustomer().getUpdatedAt());
    return entity;
  }
}
