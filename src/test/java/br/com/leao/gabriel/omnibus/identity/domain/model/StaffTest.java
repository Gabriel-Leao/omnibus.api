package br.com.leao.gabriel.omnibus.identity.domain.model;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.EMPLOYEE_CODE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.HIRED_AT;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PASSWORD_HASH;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.staff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class StaffTest {

  private static final String ENCODED_PASSWORD = "encoded-password-chosen-by-staff";

  @Test
  @DisplayName("Should create a staff member pending activation and without password")
  void shouldCreateStaffPendingActivationWithoutPassword() {
    // when
    Staff staff =
        Staff.createByAdmin(
            STAFF_NAME,
            STAFF_EMAIL,
            StaffRole.EDITOR,
            EMPLOYEE_CODE,
            StaffDepartment.CATALOG,
            HIRED_AT);

    // then
    assertThat(staff.getId()).isNull();
    assertThat(staff.getCreatedAt()).isNull();
    assertThat(staff.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(staff.getAccountType()).isEqualTo(AccountType.STAFF);
    assertThat(staff.getPasswordHash()).isNull();
    assertThat(staff.getName()).isEqualTo(STAFF_NAME);
    assertThat(staff.getEmail()).isEqualTo(STAFF_EMAIL);
    assertThat(staff.getRole()).isEqualTo(StaffRole.EDITOR);
    assertThat(staff.getEmployeeCode()).isEqualTo(EMPLOYEE_CODE);
    assertThat(staff.getDepartment()).isEqualTo(StaffDepartment.CATALOG);
    assertThat(staff.getHiredAt()).isEqualTo(HIRED_AT);
  }

  @Test
  @DisplayName("Should allow a staff member without department")
  void shouldAllowStaffWithoutDepartment() {
    // when
    Staff staff =
        Staff.createByAdmin(
            STAFF_NAME, STAFF_EMAIL, StaffRole.VIEWER, EMPLOYEE_CODE, null, HIRED_AT);

    // then
    assertThat(staff.getDepartment()).isNull();
  }

  @Test
  @DisplayName("Should reject a staff member without role")
  void shouldRejectMissingRole() {
    // when / then
    assertThatThrownBy(
            () ->
                Staff.createByAdmin(
                    STAFF_NAME, STAFF_EMAIL, null, EMPLOYEE_CODE, StaffDepartment.IT, HIRED_AT))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Role must not be null");
  }

  @Test
  @DisplayName("Should reject a staff member without employee code")
  void shouldRejectMissingEmployeeCode() {
    // when / then
    assertThatThrownBy(
            () ->
                Staff.createByAdmin(
                    STAFF_NAME, STAFF_EMAIL, StaffRole.VIEWER, null, StaffDepartment.IT, HIRED_AT))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Employee code must not be null");
  }

  @Test
  @DisplayName("Should reject a staff member without hire date")
  void shouldRejectMissingHireDate() {
    // when / then
    assertThatThrownBy(
            () ->
                Staff.createByAdmin(
                    STAFF_NAME,
                    STAFF_EMAIL,
                    StaffRole.VIEWER,
                    EMPLOYEE_CODE,
                    StaffDepartment.IT,
                    null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Hired at must not be null");
  }

  @Test
  @DisplayName("Should require an id when reconstructing a persisted staff member")
  void shouldRequireIdWhenReconstructing() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                Staff.reconstruct(
                    null,
                    STAFF_NAME,
                    STAFF_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.ACTIVE,
                    now,
                    now,
                    null,
                    StaffRole.ADMIN,
                    EMPLOYEE_CODE,
                    StaffDepartment.IT,
                    LocalDate.now()))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should activate a pending staff member with the chosen password")
  void shouldActivatePendingStaff() {
    // given
    Staff pending = IdentityFixtures.pendingStaff();

    // when
    Staff activated = pending.activate(ENCODED_PASSWORD);

    // then
    assertThat(activated.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(activated.getPasswordHash()).isEqualTo(ENCODED_PASSWORD);
    assertThat(activated.getId()).isEqualTo(STAFF_ID);
    assertThat(activated.getName()).isEqualTo(pending.getName());
    assertThat(activated.getEmail()).isEqualTo(pending.getEmail());
    assertThat(activated.getRole()).isEqualTo(pending.getRole());
    assertThat(activated.getEmployeeCode()).isEqualTo(pending.getEmployeeCode());
    assertThat(activated.getDepartment()).isEqualTo(pending.getDepartment());
    assertThat(activated.getHiredAt()).isEqualTo(pending.getHiredAt());
    assertThat(activated.getCreatedAt()).isEqualTo(pending.getCreatedAt());
    assertThat(activated.getUpdatedAt()).isAfter(pending.getUpdatedAt());
  }

  @Test
  @DisplayName("Should leave the original staff member untouched when activating")
  void shouldNotMutateOriginalStaffOnActivation() {
    // given
    Staff pending = IdentityFixtures.pendingStaff();

    // when
    pending.activate(ENCODED_PASSWORD);

    // then
    assertThat(pending.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(pending.getPasswordHash()).isNull();
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should only activate staff members that are pending activation")
  @EnumSource(
      value = UserStatus.class,
      names = "PENDING_ACTIVATION",
      mode = EnumSource.Mode.EXCLUDE)
  void shouldNotActivateStaffThatIsNotPending(UserStatus status) {
    // given
    Staff staff = staff(status, StaffRole.VIEWER);

    // when / then
    assertThatThrownBy(() -> staff.activate(ENCODED_PASSWORD))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Only pending staff accounts can be activated");
  }

  @Test
  @DisplayName("Should reject a null password hash when activating")
  void shouldRejectNullPasswordHashOnActivation() {
    // given
    Staff pending = IdentityFixtures.pendingStaff();

    // when / then
    assertThatThrownBy(() -> pending.activate(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Password hash must not be null");
  }
}
