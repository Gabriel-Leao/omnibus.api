package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.EMPLOYEE_CODE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.StaffPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.StaffJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.time.Instant;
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
class StaffPersistenceAdapterTest {

  private static final UUID ID = UUID.fromString(STAFF_ID);
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T10:00:00Z");
  private final StaffPersistenceMapper mapper = new StaffPersistenceMapper() {};
  @Mock private StaffJpaRepository jpaRepository;
  private StaffPersistenceAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new StaffPersistenceAdapter(jpaRepository, mapper);
  }

  @Test
  @DisplayName("Should insert a staff member that has no id yet and return it with its new id")
  void shouldInsertNewStaff() {
    // given
    Staff created =
        Staff.createByAdmin(
            IdentityFixtures.STAFF_NAME,
            STAFF_EMAIL,
            StaffRole.EDITOR,
            EMPLOYEE_CODE,
            null,
            IdentityFixtures.HIRED_AT);
    when(jpaRepository.save(any(StaffJpaEntity.class)))
        .thenAnswer(
            invocation -> {
              StaffJpaEntity entity = invocation.getArgument(0);
              entity.setId(ID);
              entity.setCreatedAt(CREATED_AT);
              entity.setUpdatedAt(CREATED_AT);
              return entity;
            });

    // when
    Staff saved = adapter.save(created);

    // then
    verify(jpaRepository, never()).findById(any());
    assertThat(saved.getId()).isEqualTo(STAFF_ID);
    assertThat(saved.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(saved.getPasswordHash()).isNull();
  }

  @Test
  @DisplayName("Should update the managed entity of an existing staff member, keeping audit dates")
  void shouldUpdateExistingStaffInPlace() {
    // given
    StaffJpaEntity managed = mapper.toEntity(IdentityFixtures.pendingStaff());
    managed.setCreatedAt(CREATED_AT);
    managed.setUpdatedAt(UPDATED_AT);
    when(jpaRepository.findById(ID)).thenReturn(Optional.of(managed));
    when(jpaRepository.save(any(StaffJpaEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    Staff activated = IdentityFixtures.pendingStaff().activate("encoded-password");

    // when
    Staff saved = adapter.save(activated);

    // then
    ArgumentCaptor<StaffJpaEntity> entity = ArgumentCaptor.forClass(StaffJpaEntity.class);
    verify(jpaRepository).save(entity.capture());
    assertThat(entity.getValue()).isSameAs(managed);
    assertThat(entity.getValue().getCreatedAt()).isEqualTo(CREATED_AT);
    assertThat(saved.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(saved.getPasswordHash()).isEqualTo("encoded-password");
  }

  @Test
  @DisplayName("Should fail instead of silently inserting when the staff member to update is gone")
  void shouldFailWhenExistingStaffIsMissing() {
    // given
    when(jpaRepository.findById(ID)).thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> adapter.save(IdentityFixtures.pendingStaff()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(STAFF_ID);
    verify(jpaRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should delegate the existence checks by email and by employee code")
  void shouldCheckExistence() {
    // given
    when(jpaRepository.existsByEmail(STAFF_EMAIL)).thenReturn(true);
    when(jpaRepository.existsByEmployeeCode(EMPLOYEE_CODE)).thenReturn(true);

    // then
    assertThat(adapter.existsByEmail(STAFF_EMAIL)).isTrue();
    assertThat(adapter.existsByEmployeeCode(EMPLOYEE_CODE)).isTrue();
  }

  @Test
  @DisplayName("Should find a staff member by email")
  void shouldFindByEmail() {
    // given
    StaffJpaEntity entity = mapper.toEntity(IdentityFixtures.activeStaff(StaffRole.ADMIN));
    entity.setCreatedAt(CREATED_AT);
    entity.setUpdatedAt(UPDATED_AT);
    when(jpaRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.of(entity));

    // when
    Optional<Staff> found = adapter.findByEmail(STAFF_EMAIL);

    // then
    assertThat(found).isPresent();
    assertThat(found.get().getRole()).isEqualTo(StaffRole.ADMIN);
  }

  @Test
  @DisplayName("Should not query the database for null arguments")
  void shouldNotQueryForNullArguments() {
    // then
    assertThat(adapter.findById(null)).isEmpty();
    assertThat(adapter.findByEmail(null)).isEmpty();
    assertThat(adapter.existsByEmail(null)).isFalse();
    assertThat(adapter.existsByEmployeeCode(null)).isFalse();
    verifyNoInteractions(jpaRepository);
  }
}
