package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.RegisterStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedEmployeeCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.StaffVerificationEmailEvent;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastra contas de colaboradores em nome de um administrador.
 *
 * <p>A conta é persistida sem senha, no estado de ativação pendente. Um token de ativação de uso
 * único é emitido e entregue ao módulo {@code notification} por meio de um {@link
 * StaffVerificationEmailEvent}, que envia o link. A senha é escolhida posteriormente pelo
 * colaborador em {@link ActivateStaffService}.
 */
@Service
@RequiredArgsConstructor
public class RegisterStaffService implements RegisterStaffUseCase {

  private final StaffRepositoryPort staffRepositoryPort;
  private final VerificationTokenIssuer verificationTokenIssuer;
  private final ApplicationEventPublisher eventPublisher;

  @Value("${spring.mail.prefix}")
  private String emailPrefix;

  /**
   * Cria uma conta de colaborador e publica o evento que dispara seu e-mail de ativação.
   *
   * <p>O e-mail deve conter o prefixo corporativo configurado ({@code spring.mail.prefix}), e nem o
   * e-mail nem o código de funcionário podem já estar em uso. Passando nas validações, a conta é
   * salva, um token de ativação é emitido e um {@link StaffVerificationEmailEvent} é publicado.
   *
   * <p>Tudo executa em uma única transação, e o evento só é entregue aos listeners após o commit,
   * garantindo que nenhum e-mail seja enviado para um cadastro desfeito.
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
  @Override
  @Transactional
  public void execute(
      String name,
      String email,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt) {
    isValidStaff(email, employeeCode);

    Staff createdStaff = Staff.createByAdmin(name, email, role, employeeCode, department, hiredAt);
    Staff savedStaff = staffRepositoryPort.save(createdStaff);
    String activationToken = verificationTokenIssuer.issueStaffActivationToken(savedStaff.getId());
    eventPublisher.publishEvent(
        new StaffVerificationEmailEvent(
            savedStaff.getEmail(),
            savedStaff.getName(),
            activationToken,
            TokenType.ACCOUNT_ACTIVATION.getEmailSubject(),
            TokenType.ACCOUNT_ACTIVATION.getEmailTag()));
  }

  private void isValidStaff(String email, String employeeCode) {
    if (!email.contains(emailPrefix)) {
      throw new InvalidStaffEmailException();
    }

    if (staffRepositoryPort.existsByEmail(email)) {
      throw new DuplicatedStaffEmailException();
    }

    if (staffRepositoryPort.existsByEmployeeCode(employeeCode)) {
      throw new DuplicatedEmployeeCodeException();
    }
  }
}
