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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registers staff accounts on behalf of an administrator.
 *
 * <p>The account is persisted without a password, in the pending activation state. A single-use
 * activation token is then issued and handed to the notification module through a {@link
 * StaffVerificationEmailEvent}, which delivers the link. The password is chosen later by the staff
 * member, in {@link ActivateStaffService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterStaffService implements RegisterStaffUseCase {

  private final StaffRepositoryPort staffRepositoryPort;
  private final VerificationTokenIssuer verificationTokenIssuer;
  private final ApplicationEventPublisher eventPublisher;

  @Value("${spring.mail.prefix}")
  private String emailPrefix;

  /**
   * Creates a staff account and publishes the event that triggers its activation email.
   *
   * <p>The email address must contain the configured staff email prefix ({@code
   * spring.mail.prefix}), and neither the email address nor the employee code may already be in
   * use. When the checks pass, the account is saved, an activation token is issued, and a {@link
   * StaffVerificationEmailEvent} is published.
   *
   * <p>Everything runs in one transaction, and the event is delivered to listeners only after that
   * transaction commits, so no email is sent for a registration that was rolled back.
   *
   * @param name         the staff member's full name
   * @param email        the staff member's email address
   * @param role         the role granted to the staff member
   * @param employeeCode the unique employee code
   * @param department   the staff member's department, which may be {@code null}
   * @param hiredAt      the date on which the staff member was hired
   * @throws InvalidStaffEmailException when the email address does not contain the configured staff
   *                                    email prefix
   * @throws DuplicatedStaffEmailException when a staff member with the same email address already
   *                                       exists
   * @throws DuplicatedEmployeeCodeException when a staff member with the same employee code already
   *                                         exists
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
    if (!email.contains((emailPrefix))) {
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
