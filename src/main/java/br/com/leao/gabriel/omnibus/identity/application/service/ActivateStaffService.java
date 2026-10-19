package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.StaffRegisterEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Activates staff accounts that an administrator has created, using the single-use token delivered
 * by email.
 *
 * <p>Activation is the point at which the staff member sets their own password. Because only the
 * hash of a token is stored, the service resolves the token by its hash, then confirms that its
 * owner is a staff account still awaiting activation before applying any change. The token is
 * revoked in the same transaction, so a second attempt with the same link fails.
 */
@Service
@RequiredArgsConstructor
public class ActivateStaffService implements ActivateStaffUseCase {

  private final ActivationTokenGeneratorPort tokenGenerator;
  private final UserTokenRepositoryPort tokenRepository;
  private final StaffRepositoryPort staffRepositoryPort;
  private final PasswordEncoderPort passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * Validates the activation token, sets the staff member's password and activates the account.
   *
   * <p>The token is looked up by hash among the active {@code ACCOUNT_ACTIVATION} tokens. Its owner
   * must exist as a staff member and still be in the pending activation state. The token is then
   * revoked, the account is saved as active with the encoded password, and a {@link
   * StaffRegisterEvent} is published so that the welcome email is sent once the transaction
   * commits.
   *
   * <p>Every failure raises the same exception, so a caller cannot tell whether the token never
   * existed, has expired, was already used, or belongs to a different kind of account. Everything
   * runs in one transaction: if any step fails, the token is not consumed.
   *
   * @param token       the plain-text activation token received by email
   * @param rawPassword the plain-text password chosen by the staff member
   * @throws InvalidActivationTokenException when the token is unknown, expired, already used, or
   *                                         does not belong to a staff account awaiting activation
   */
  @Override
  @Transactional
  public void execute(String token, String rawPassword) {
    UserToken userToken =
        tokenRepository
            .findActiveByTokenHash(tokenGenerator.hash(token), TokenType.ACCOUNT_ACTIVATION)
            .orElseThrow(InvalidActivationTokenException::new);

    Staff staff =
        staffRepositoryPort
            .findById(UUID.fromString(userToken.getUserId()))
            .orElseThrow(InvalidActivationTokenException::new);

    if (staff.getStatus() != UserStatus.PENDING_ACTIVATION) {
      throw new InvalidActivationTokenException();
    }

    tokenRepository.save(userToken.revoke());
    staffRepositoryPort.save(staff.activate(passwordEncoder.encode(rawPassword)));

    eventPublisher.publishEvent(new StaffRegisterEvent(staff.getEmail(), staff.getName()));
  }
}
