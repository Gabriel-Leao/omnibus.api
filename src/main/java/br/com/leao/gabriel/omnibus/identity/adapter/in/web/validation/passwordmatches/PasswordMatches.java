package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida se os campos de senha de um objeto coincidem.
 */
@Documented
@Constraint(validatedBy = PasswordMatchesValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordMatches {

  /**
   * Retorna a mensagem padrão de validação.
   */
  String message() default "Passwords do not match";

  /**
   * Retorna os grupos de validação.
   */
  Class<?>[] groups() default {};

  /**
   * Retorna os tipos de payload de validação.
   */
  Class<? extends Payload>[] payload() default {};
}
