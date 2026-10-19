package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;

/**
 * Use case for activating a staff account that an administrator has created.
 */
public interface ActivateStaffUseCase {

  /**
   * Activates the staff account associated with the given token and sets its password.
   *
   * <p>On success the token is revoked, so it cannot be used again, and the staff member is
   * notified that the registration is complete.
   *
   * @param token       the plain-text activation token received by email
   * @param rawPassword the plain-text password chosen by the staff member
   * @throws InvalidActivationTokenException when the token is unknown, expired, already used, or
   *                                         does not belong to a staff account awaiting activation
   */
  void execute(String token, String rawPassword);
}
