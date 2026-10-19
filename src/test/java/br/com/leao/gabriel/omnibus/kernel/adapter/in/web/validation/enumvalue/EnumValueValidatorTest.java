package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.validation.enumvalue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EnumValueValidatorTest {

  @Mock private EnumValue annotation;
  @Mock private ConstraintValidatorContext context;
  @Mock private ConstraintValidatorContext.ConstraintViolationBuilder violationBuilder;

  private EnumValueValidator validator;

  @BeforeEach
  void setUp() {
    doReturn(CustomerStatus.class).when(annotation).enumClass();
    validator = new EnumValueValidator();
    validator.initialize(annotation);
  }

  @Test
  @DisplayName("Should accept the exact name of an enum constant")
  void shouldAcceptEnumConstantName() {
    // then
    assertThat(validator.isValid("ACTIVE", context)).isTrue();
    verify(context, never()).disableDefaultConstraintViolation();
  }

  @Test
  @DisplayName("Should reject a value that is not a constant and list the accepted ones")
  void shouldRejectUnknownValueListingTheOptions() {
    // given
    when(context.buildConstraintViolationWithTemplate("Must be one of: ACTIVE, INACTIVE"))
        .thenReturn(violationBuilder);

    // when
    boolean valid = validator.isValid("DELETED", context);

    // then
    assertThat(valid).isFalse();
    verify(context).disableDefaultConstraintViolation();
    verify(violationBuilder).addConstraintViolation();
  }

  @Test
  @DisplayName("Should be case sensitive")
  void shouldBeCaseSensitive() {
    // given
    when(context.buildConstraintViolationWithTemplate("Must be one of: ACTIVE, INACTIVE"))
        .thenReturn(violationBuilder);

    // then
    assertThat(validator.isValid("active", context)).isFalse();
  }

  @Test
  @DisplayName("Should leave a missing value to the not-null rules")
  void shouldIgnoreNull() {
    // then
    assertThat(validator.isValid(null, context)).isTrue();
    verifyNoInteractions(context);
  }

  enum CustomerStatus {
    ACTIVE,
    INACTIVE
  }
}
