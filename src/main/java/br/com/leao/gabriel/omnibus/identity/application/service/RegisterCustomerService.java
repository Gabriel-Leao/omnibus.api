package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.RegisterCustomerUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.event.DuplicateRegistrationAttemptedEvent;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles customer registration. To avoid user enumeration, this service always completes
 * successfully from the caller's perspective, regardless of whether the email was already
 * registered — the actual outcome is only communicated via email.
 */
@Service
@RequiredArgsConstructor
public class RegisterCustomerService implements RegisterCustomerUseCase {

  private final CustomerRepositoryPort customerRepository;
  private final PasswordEncoderPort passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;
  private final VerificationTokenIssuer verificationTokenIssuer;

  /**
   * Registers a customer, or quietly notifies the existing account holder when the email address is
   * already registered.
   *
   * <p>For a new email address, the password is encoded, the customer is saved in the pending
   * activation state, an activation code is issued, and an {@link OtpIssuedEvent} is published. For
   * an address that is already registered, a {@link DuplicateRegistrationAttemptedEvent} is
   * published instead and the method returns normally. Both outcomes look identical to the caller,
   * which prevents user enumeration.
   *
   * @param name        the customer's full name
   * @param email       the customer's email address
   * @param rawPassword the plain-text password chosen by the customer
   * @param birthDate   the customer's date of birth
   * @param photoUrl    the public URL of the customer's photo, which may be {@code null}
   */
  @Override
  @Transactional
  public void execute(
      String name, String email, String rawPassword, LocalDate birthDate, String photoUrl) {
    if (customerRepository.existsByEmail(email)) {
      eventPublisher.publishEvent(new DuplicateRegistrationAttemptedEvent(email));
      return;
    }

    var passwordHash = passwordEncoder.encode(rawPassword);
    Customer customer = Customer.register(name, email, passwordHash, birthDate, photoUrl);
    Customer savedCustomer = customerRepository.save(customer);

    String code =
        verificationTokenIssuer.issue(savedCustomer.getId(), TokenType.ACCOUNT_ACTIVATION);
    eventPublisher.publishEvent(
        new OtpIssuedEvent(
            savedCustomer.getEmail(),
            savedCustomer.getName(),
            code,
            TokenType.ACCOUNT_ACTIVATION.getEmailSubject(),
            TokenType.ACCOUNT_ACTIVATION.getEmailTag()));
  }
}
