package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches;

import static org.assertj.core.api.Assertions.assertThat;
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
class PasswordMatchesValidatorTest {

  @Mock private ConstraintValidatorContext context;
  @Mock private ConstraintValidatorContext.ConstraintViolationBuilder violationBuilder;

  @Mock
  private ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext
      nodeBuilder;

  private PasswordMatchesValidator validator;

  @BeforeEach
  void setUp() {
    validator = new PasswordMatchesValidator();
  }

  @Test
  @DisplayName("Should accept a password equal to its confirmation")
  void shouldAcceptMatchingPasswords() {
    // then
    assertThat(validator.isValid(pair("Password@123", "Password@123"), context)).isTrue();
    verifyNoInteractions(context);
  }

  @Test
  @DisplayName("Should reject a confirmation that differs and report it on confirmPassword")
  void shouldRejectDifferentPasswordsOnTheConfirmationField() {
    // given
    when(context.buildConstraintViolationWithTemplate("Passwords do not match"))
        .thenReturn(violationBuilder);
    when(violationBuilder.addPropertyNode("confirmPassword")).thenReturn(nodeBuilder);

    // when
    boolean valid = validator.isValid(pair("Password@123", "Password@124"), context);

    // then
    assertThat(valid).isFalse();
    verify(context).disableDefaultConstraintViolation();
    verify(nodeBuilder).addConstraintViolation();
  }

  @Test
  @DisplayName("Should be case sensitive")
  void shouldBeCaseSensitive() {
    // given
    when(context.buildConstraintViolationWithTemplate("Passwords do not match"))
        .thenReturn(violationBuilder);
    when(violationBuilder.addPropertyNode("confirmPassword")).thenReturn(nodeBuilder);

    // then
    assertThat(validator.isValid(pair("Password@123", "password@123"), context)).isFalse();
  }

  @Test
  @DisplayName("Should leave a missing password to the not-blank rules")
  void shouldIgnoreMissingPassword() {
    // then
    assertThat(validator.isValid(pair(null, "Password@123"), context)).isTrue();
  }

  @Test
  @DisplayName("Should leave a missing confirmation to the not-blank rules")
  void shouldIgnoreMissingConfirmation() {
    // then
    assertThat(validator.isValid(pair("Password@123", null), context)).isTrue();
  }

  private static PasswordConfirmable pair(String password, String confirmPassword) {
    return new PasswordConfirmable() {
      @Override
      public String password() {
        return password;
      }

      @Override
      public String confirmPassword() {
        return confirmPassword;
      }
    };
  }
}
