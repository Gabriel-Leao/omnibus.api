package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VerifyCodeRequestTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  @DisplayName("Should accept a six digit code, including leading zeros")
  void shouldAcceptSixDigitCode() {
    // then
    assertThat(violationsOf(new VerifyCodeRequest("maria@example.com", "012345"))).isEmpty();
  }

  @ParameterizedTest(name = "code \"{0}\"")
  @DisplayName("Should reject anything that is not exactly six digits")
  @ValueSource(strings = {"12345", "1234567", "12345a", "12 456", "", " "})
  void shouldRejectMalformedCode(String code) {
    // then
    assertThat(violationsOf(new VerifyCodeRequest("maria@example.com", code))).contains("code");
  }

  @Test
  @DisplayName("Should reject a malformed email")
  void shouldRejectInvalidEmail() {
    // then
    assertThat(violationsOf(new VerifyCodeRequest("not-an-email", "123456")))
        .containsExactly("email");
  }

  private static Set<String> violationsOf(VerifyCodeRequest request) {
    return VALIDATOR.validate(request).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }
}
