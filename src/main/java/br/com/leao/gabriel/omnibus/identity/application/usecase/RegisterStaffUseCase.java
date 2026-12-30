package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedEmployeeCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import java.time.LocalDate;

/**
 * Caso de uso para cadastro de uma nova conta de colaborador.
 */
public interface RegisterStaffUseCase {

  /**
   * Cadastra um colaborador em nome de um administrador e dispara o e-mail de ativação.
   *
   * <p>A conta é criada sem senha, no estado de ativação pendente. O colaborador escolhe a própria
   * senha depois, por meio de {@link ActivateStaffUseCase}.
   *
   * @param name         nome completo do colaborador
   * @param email        endereço de e-mail do colaborador
   * @param role         papel concedido ao colaborador
   * @param employeeCode código único do funcionário
   * @param department   departamento do colaborador, podendo ser {@code null}
   * @param hiredAt      data de contratação do colaborador
   * @throws InvalidStaffEmailException quando o e-mail não contém o prefixo corporativo
   *                                    configurado
   * @throws DuplicatedStaffEmailException quando já existe um colaborador com o mesmo e-mail
   * @throws DuplicatedEmployeeCodeException quando já existe um colaborador com o mesmo código
   */
  void execute(
      String name,
      String email,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt);
}
