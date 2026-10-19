package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StaffPersistenceMapperTest {

  private final StaffPersistenceMapper mapper = new StaffPersistenceMapper() {};

  @Test
  @DisplayName("Should copy every staff field to the entity")
  void shouldMapDomainToEntity() {
    // given
    Staff staff = IdentityFixtures.activeStaff(StaffRole.MANAGER);

    // when
    StaffJpaEntity entity = mapper.toEntity(staff);

    // then
    assertThat(entity.getId()).isEqualTo(UUID.fromString(STAFF_ID));
    assertThat(entity.getName()).isEqualTo(staff.getName());
    assertThat(entity.getEmail()).isEqualTo(staff.getEmail());
    assertThat(entity.getPasswordHash()).isEqualTo(staff.getPasswordHash());
    assertThat(entity.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(entity.getRole()).isEqualTo(StaffRole.MANAGER);
    assertThat(entity.getEmployeeCode()).isEqualTo(staff.getEmployeeCode());
    assertThat(entity.getDepartment()).isEqualTo(staff.getDepartment());
    assertThat(entity.getHiredAt()).isEqualTo(staff.getHiredAt());
  }

  @Test
  @DisplayName("Should keep the missing password of a staff member awaiting activation")
  void shouldKeepMissingPasswordOfPendingStaff() {
    // when
    StaffJpaEntity entity = mapper.toEntity(IdentityFixtures.pendingStaff());

    // then
    assertThat(entity.getPasswordHash()).isNull();
    assertThat(entity.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
  }

  @Test
  @DisplayName("Should rebuild the same staff member from its entity")
  void shouldRoundTripStaff() {
    // given
    Staff original = IdentityFixtures.activeStaff(StaffRole.EDITOR);
    StaffJpaEntity entity = mapper.toEntity(original);
    entity.setCreatedAt(original.getCreatedAt());
    entity.setUpdatedAt(original.getUpdatedAt());

    // when
    Staff rebuilt = mapper.toDomain(entity);

    // then
    assertThat(rebuilt.getId()).isEqualTo(original.getId());
    assertThat(rebuilt.getRole()).isEqualTo(StaffRole.EDITOR);
    assertThat(rebuilt.getEmployeeCode()).isEqualTo(original.getEmployeeCode());
    assertThat(rebuilt.getDepartment()).isEqualTo(original.getDepartment());
    assertThat(rebuilt.getHiredAt()).isEqualTo(original.getHiredAt());
    assertThat(rebuilt.getStatus()).isEqualTo(UserStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should update a managed entity in place without touching id or audit dates")
  void shouldUpdateManagedEntityKeepingIdAndAuditDates() {
    // given
    Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");
    Instant updatedAt = Instant.parse("2026-01-02T10:00:00Z");
    UUID id = UUID.fromString(STAFF_ID);
    StaffJpaEntity managed = new StaffJpaEntity();
    managed.setId(id);
    managed.setCreatedAt(createdAt);
    managed.setUpdatedAt(updatedAt);
    Staff activated = IdentityFixtures.pendingStaff().activate("encoded-password");

    // when
    StaffJpaEntity result = mapper.updateEntity(managed, activated);

    // then
    assertThat(result).isSameAs(managed);
    assertThat(result.getId()).isEqualTo(id);
    assertThat(result.getCreatedAt()).isEqualTo(createdAt);
    assertThat(result.getUpdatedAt()).isEqualTo(updatedAt);
    assertThat(result.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(result.getPasswordHash()).isEqualTo("encoded-password");
    assertThat(result.getEmployeeCode()).isEqualTo(activated.getEmployeeCode());
  }
}
