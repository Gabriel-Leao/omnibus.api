package br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.minimumage;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.Period;

/**
 * Valida se uma data de nascimento satisfaz uma idade mínima configurada.
 */
public class MinimumAgeValidator implements ConstraintValidator<MinimumAge, LocalDate> {

  private int minimumAge;

  /**
   * Inicializa o validador com a idade mínima configurada.
   *
   * @param constraintAnnotation configuração da constraint de validação
   */
  @Override
  public void initialize(MinimumAge constraintAnnotation) {
    this.minimumAge = constraintAnnotation.value();
  }

  /**
   * Verifica se a data de nascimento informada atende à idade mínima.
   */
  @Override
  public boolean isValid(LocalDate birthDate, ConstraintValidatorContext context) {
    if (birthDate == null) {
      return true;
    }
    return Period.between(birthDate, LocalDate.now()).getYears() >= minimumAge;
  }
}
