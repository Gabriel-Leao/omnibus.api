package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActivateStaffRequestTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final String PASSWORD = "Password@123";

  @Test
  @DisplayName("Should accept a token with a matching password and confirmation")
  void shouldAcceptValidRequest() {
    // then
    assertThat(violationsOf(new ActivateStaffRequest("token", PASSWORD, PASSWORD))).isEmpty();
  }

  @Test
  @DisplayName("Should reject a blank token")
  void shouldRejectBlankToken() {
    // then
    assertThat(violationsOf(new ActivateStaffRequest(" ", PASSWORD, PASSWORD)))
        .containsExactly("token");
  }

  @Test
  @DisplayName("Should reject a password shorter than eight characters")
  void shouldRejectShortPassword() {
    // then
    assertThat(violationsOf(new ActivateStaffRequest("token", "Ab@1", "Ab@1")))
        .containsExactly("password");
  }

  @Test
  @DisplayName("Should reject a password longer than 72 characters")
  void shouldRejectLongPassword() {
    // given
    String tooLong = "a".repeat(73);

    // then
    assertThat(violationsOf(new ActivateStaffRequest("token", tooLong, tooLong)))
        .containsExactly("password");
  }

  @Test
  @DisplayName("Should report a different confirmation on the confirmPassword field")
  void shouldRejectDifferentConfirmation() {
    // then
    assertThat(violationsOf(new ActivateStaffRequest("token", PASSWORD, "Password@124")))
        .containsExactly("confirmPassword");
  }

  private static Set<String> violationsOf(ActivateStaffRequest request) {
    return VALIDATOR.validate(request).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }
}
