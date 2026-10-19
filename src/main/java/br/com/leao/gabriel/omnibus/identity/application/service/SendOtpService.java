package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.SendOtpUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.ResendCooldownActiveException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles requests to send verification OTPs to customers.
 */
@Service
@RequiredArgsConstructor
public class SendOtpService implements SendOtpUseCase {

  private final CustomerRepositoryPort customerRepositoryPort;
  private final VerificationTokenIssuer verificationTokenIssuer;
  private final ApplicationEventPublisher eventPublisher;
  private final UserTokenRepositoryPort userTokenRepository;

  /**
   * Sends a verification OTP when the customer is eligible and the resend cooldown has elapsed.
   *
   * @param email     the customer's email address
   * @param tokenType the purpose of the OTP
   */
  @Override
  @Transactional
  public void execute(String email, TokenType tokenType) {
    var customerOptional = customerRepositoryPort.findByEmail(email);

    if (customerOptional.isEmpty()) {
      return;
    }

    var customer = customerOptional.get();

    if (!customer.canUseOtp(tokenType)) {
      return;
    }

    var token =
        userTokenRepository.findLatestByUserIdAndType(customer.getId(), tokenType).orElse(null);

    if (token != null && !token.isResendAllowed()) {
      throw new ResendCooldownActiveException();
    }

    var otp = verificationTokenIssuer.issue(customer.getId(), tokenType);

    eventPublisher.publishEvent(
        new OtpIssuedEvent(
            customer.getEmail(),
            customer.getName(),
            otp,
            tokenType.getEmailSubject(),
            tokenType.getEmailTag()));
  }
}
