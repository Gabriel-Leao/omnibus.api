package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.validation.enumvalue;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que um valor corresponde a uma das constantes de um enum especificado.
 */
@Documented
@Constraint(validatedBy = EnumValueValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EnumValue {

  /**
   * Retorna o tipo enum cujas constantes são aceitas.
   */
  Class<? extends Enum<?>> enumClass();

  /**
   * Retorna a mensagem padrão de validação.
   */
  String message() default "Value must be one of the accepted options";

  /**
   * Retorna os grupos de validação.
   */
  Class<?>[] groups() default {};

  /**
   * Retorna os tipos de payload de validação.
   */
  Class<? extends Payload>[] payload() default {};
}
