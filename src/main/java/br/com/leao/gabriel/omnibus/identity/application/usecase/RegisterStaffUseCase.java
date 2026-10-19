package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedEmployeeCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import java.time.LocalDate;

/**
 * Use case for registering a new staff account.
 */
public interface RegisterStaffUseCase {

  /**
   * Registers a staff member on behalf of an administrator and triggers the activation email.
   *
   * <p>The account is created without a password, in the pending activation state. The staff member
   * chooses a password later, through {@link ActivateStaffUseCase}.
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
  void execute(
      String name,
      String email,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt);
}
