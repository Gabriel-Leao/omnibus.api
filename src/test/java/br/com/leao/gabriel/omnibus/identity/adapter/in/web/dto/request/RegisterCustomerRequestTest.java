package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RegisterCustomerRequestTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final String PASSWORD = "Password@123";

  @Test
  @DisplayName("Should accept a complete and valid registration")
  void shouldAcceptValidRequest() {
    // then
    assertThat(violationsOf(request("Maria Silva", "maria@example.com", PASSWORD, PASSWORD)))
        .isEmpty();
  }

  @Test
  @DisplayName("Should accept a registration without photo")
  void shouldAcceptMissingPhoto() {
    // given
    var request =
        new RegisterCustomerRequest(
            "Maria Silva",
            "maria@example.com",
            PASSWORD,
            PASSWORD,
            LocalDate.now().minusYears(30),
            null);

    // then
    assertThat(violationsOf(request)).isEmpty();
  }

  @Test
  @DisplayName("Should reject a name shorter than three characters")
  void shouldRejectShortName() {
    // then
    assertThat(violationsOf(request("Ma", "maria@example.com", PASSWORD, PASSWORD)))
        .containsExactly("name");
  }

  @Test
  @DisplayName("Should reject a blank name")
  void shouldRejectBlankName() {
    // then
    assertThat(violationsOf(request("   ", "maria@example.com", PASSWORD, PASSWORD)))
        .contains("name");
  }

  @Test
  @DisplayName("Should reject a malformed email")
  void shouldRejectInvalidEmail() {
    // then
    assertThat(violationsOf(request("Maria Silva", "not-an-email", PASSWORD, PASSWORD)))
        .containsExactly("email");
  }

  @Test
  @DisplayName("Should reject a password shorter than eight characters")
  void shouldRejectShortPassword() {
    // then
    assertThat(violationsOf(request("Maria Silva", "maria@example.com", "Ab@1", "Ab@1")))
        .containsExactly("password");
  }

  @Test
  @DisplayName("Should reject a password longer than 72 characters, the BCrypt limit")
  void shouldRejectPasswordLongerThanBcryptLimit() {
    // given
    String tooLong = "a".repeat(73);

    // then
    assertThat(violationsOf(request("Maria Silva", "maria@example.com", tooLong, tooLong)))
        .containsExactly("password");
  }

  @Test
  @DisplayName("Should report a different confirmation on the confirmPassword field")
  void shouldRejectDifferentConfirmation() {
    // then
    assertThat(violationsOf(request("Maria Silva", "maria@example.com", PASSWORD, "Password@124")))
        .containsExactly("confirmPassword");
  }

  @Test
  @DisplayName("Should reject someone under 18")
  void shouldRejectMinor() {
    // given
    var request =
        new RegisterCustomerRequest(
            "Maria Silva",
            "maria@example.com",
            PASSWORD,
            PASSWORD,
            LocalDate.now().minusYears(17),
            null);

    // then
    assertThat(violationsOf(request)).containsExactly("birthDate");
  }

  @Test
  @DisplayName("Should reject a birth date in the future")
  void shouldRejectFutureBirthDate() {
    // given
    var request =
        new RegisterCustomerRequest(
            "Maria Silva",
            "maria@example.com",
            PASSWORD,
            PASSWORD,
            LocalDate.now().plusDays(1),
            null);

    // then
    assertThat(violationsOf(request)).contains("birthDate");
  }

  @Test
  @DisplayName("Should reject a photo that is not a URL")
  void shouldRejectInvalidPhotoUrl() {
    // given
    var request =
        new RegisterCustomerRequest(
            "Maria Silva",
            "maria@example.com",
            PASSWORD,
            PASSWORD,
            LocalDate.now().minusYears(30),
            "not a url");

    // then
    assertThat(violationsOf(request)).containsExactly("photoUrl");
  }

  private static RegisterCustomerRequest request(
      String name, String email, String password, String confirmation) {
    return new RegisterCustomerRequest(
        name, email, password, confirmation, LocalDate.now().minusYears(30), null);
  }

  private static Set<String> violationsOf(RegisterCustomerRequest request) {
    return VALIDATOR.validate(request).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }
}
