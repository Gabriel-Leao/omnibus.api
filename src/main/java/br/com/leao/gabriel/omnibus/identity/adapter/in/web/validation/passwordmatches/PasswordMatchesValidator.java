package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;

/**
 * Valida se dois campos de senha contêm o mesmo valor.
 */
public class PasswordMatchesValidator
    implements ConstraintValidator<PasswordMatches, PasswordConfirmable> {

  /**
   * Verifica se a senha e a confirmação de senha coincidem.
   */
  @Override
  public boolean isValid(PasswordConfirmable value, ConstraintValidatorContext context) {
    if (value.password() == null || value.confirmPassword() == null) {
      return true;
    }

    boolean matches = Objects.equals(value.password(), value.confirmPassword());

    if (!matches) {
      context.disableDefaultConstraintViolation();
      context
          .buildConstraintViolationWithTemplate("Passwords do not match")
          .addPropertyNode("confirmPassword")
          .addConstraintViolation();
    }

    return matches;
  }
}
