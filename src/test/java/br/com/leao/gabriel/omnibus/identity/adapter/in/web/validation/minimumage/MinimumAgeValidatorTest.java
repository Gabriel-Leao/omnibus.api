package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.minimumage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MinimumAgeValidatorTest {

  @Mock private MinimumAge annotation;
  @Mock private ConstraintValidatorContext context;

  private MinimumAgeValidator validator;

  @BeforeEach
  void setUp() {
    when(annotation.value()).thenReturn(18);
    validator = new MinimumAgeValidator();
    validator.initialize(annotation);
  }

  @Test
  @DisplayName("Should accept someone who is older than 18")
  void shouldAcceptAdult() {
    // then
    assertThat(validator.isValid(LocalDate.now().minusYears(30), context)).isTrue();
  }

  @Test
  @DisplayName("Should accept someone who turns 18 today")
  void shouldAcceptSomeoneTurningEighteenToday() {
    // then
    assertThat(validator.isValid(LocalDate.now().minusYears(18), context)).isTrue();
  }

  @Test
  @DisplayName("Should reject someone who turns 18 tomorrow")
  void shouldRejectSomeoneTurningEighteenTomorrow() {
    // then
    assertThat(validator.isValid(LocalDate.now().minusYears(18).plusDays(1), context)).isFalse();
  }

  @Test
  @DisplayName("Should reject a minor")
  void shouldRejectMinor() {
    // then
    assertThat(validator.isValid(LocalDate.now().minusYears(17), context)).isFalse();
  }

  @Test
  @DisplayName("Should reject a baby born today")
  void shouldRejectNewborn() {
    // then
    assertThat(validator.isValid(LocalDate.now(), context)).isFalse();
  }

  @Test
  @DisplayName("Should leave a missing birth date to the not-null rules")
  void shouldIgnoreMissingBirthDate() {
    // then
    assertThat(validator.isValid(null, context)).isTrue();
  }
}
