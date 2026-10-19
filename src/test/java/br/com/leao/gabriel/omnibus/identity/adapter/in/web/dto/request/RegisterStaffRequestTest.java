package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RegisterStaffRequestTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  @DisplayName("Should accept a complete and valid staff registration")
  void shouldAcceptValidRequest() {
    // then
    assertThat(violationsOf(valid())).isEmpty();
  }

  @Test
  @DisplayName("Should reject a name shorter than three characters")
  void shouldRejectShortName() {
    // given
    var request =
        new RegisterStaffRequest(
            "Jo",
            "joao@omnibus.com",
            StaffRole.EDITOR,
            "EMP-001",
            StaffDepartment.IT,
            LocalDate.now());

    // then
    assertThat(violationsOf(request)).containsExactly("name");
  }

  @Test
  @DisplayName("Should reject a malformed email")
  void shouldRejectInvalidEmail() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva",
            "not-an-email",
            StaffRole.EDITOR,
            "EMP-001",
            StaffDepartment.IT,
            LocalDate.now());

    // then
    assertThat(violationsOf(request)).containsExactly("email");
  }

  @Test
  @DisplayName("Should reject a registration without role")
  void shouldRejectMissingRole() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva", "joao@omnibus.com", null, "EMP-001", StaffDepartment.IT, LocalDate.now());

    // then
    assertThat(violationsOf(request)).containsExactly("role");
  }

  @Test
  @DisplayName("Should reject a registration without employee code")
  void shouldRejectBlankEmployeeCode() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva",
            "joao@omnibus.com",
            StaffRole.EDITOR,
            " ",
            StaffDepartment.IT,
            LocalDate.now());

    // then
    assertThat(violationsOf(request)).containsExactly("employeeCode");
  }

  @Test
  @DisplayName("Should reject a hire date in the future")
  void shouldRejectFutureHireDate() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva",
            "joao@omnibus.com",
            StaffRole.EDITOR,
            "EMP-001",
            StaffDepartment.IT,
            LocalDate.now().plusDays(1));

    // then
    assertThat(violationsOf(request)).containsExactly("hiredAt");
  }

  @Test
  @DisplayName("Should reject a registration without hire date")
  void shouldRejectMissingHireDate() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva",
            "joao@omnibus.com",
            StaffRole.EDITOR,
            "EMP-001",
            StaffDepartment.IT,
            null);

    // then
    assertThat(violationsOf(request)).containsExactly("hiredAt");
  }

  @Test
  @DisplayName("Should reject a registration without department")
  void shouldRejectMissingDepartment() {
    // given
    var request =
        new RegisterStaffRequest(
            "João Silva", "joao@omnibus.com", StaffRole.EDITOR, "EMP-001", null, LocalDate.now());

    // then
    assertThat(violationsOf(request)).containsExactly("department");
  }

  private static RegisterStaffRequest valid() {
    return new RegisterStaffRequest(
        "João Silva",
        "joao@omnibus.com",
        StaffRole.EDITOR,
        "EMP-001",
        StaffDepartment.IT,
        LocalDate.now());
  }

  private static Set<String> violationsOf(RegisterStaffRequest request) {
    return VALIDATOR.validate(request).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }
}
