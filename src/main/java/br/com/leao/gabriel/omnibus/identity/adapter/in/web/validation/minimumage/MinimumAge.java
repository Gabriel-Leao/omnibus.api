package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.minimumage;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida se uma data de nascimento atende ao requisito de idade mínima.
 */
@Documented
@Constraint(validatedBy = MinimumAgeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MinimumAge {

  /**
   * Retorna a idade mínima exigida pela validação.
   */
  int value() default 18;

  /**
   * Retorna a mensagem padrão de validação.
   */
  String message() default "User must be at least {value} years old";

  /**
   * Retorna os grupos de validação.
   */
  Class<?>[] groups() default {};

  /**
   * Retorna os tipos de payload de validação.
   */
  Class<? extends Payload>[] payload() default {};
}
