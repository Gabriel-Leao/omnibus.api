package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.validation.enumvalue;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Valida valores em relação às constantes de um enum configurado.
 */
public class EnumValueValidator implements ConstraintValidator<EnumValue, String> {

  private Class<? extends Enum<?>> enumClass;
  private String allowedValues;

  /**
   * Inicializa o validador com o tipo enum configurado pela constraint.
   *
   * @param constraintAnnotation configuração da constraint de validação
   */
  @Override
  public void initialize(EnumValue constraintAnnotation) {
    this.enumClass = constraintAnnotation.enumClass();
    this.allowedValues =
        Arrays.stream(enumClass.getEnumConstants())
            .map(Enum::name)
            .collect(Collectors.joining(", "));
  }

  /**
   * Verifica se o valor fornecido é uma constante válida do enum.
   */
  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }

    boolean isValid =
        Arrays.stream(enumClass.getEnumConstants())
            .anyMatch(constant -> constant.name().equals(value));

    if (!isValid) {
      context.disableDefaultConstraintViolation();
      context
          .buildConstraintViolationWithTemplate("Must be one of: " + allowedValues)
          .addConstraintViolation();
    }

    return isValid;
  }
}
