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
 * Trata o cadastro de clientes. Para evitar enumeração de usuários, este serviço sempre conclui com
 * sucesso sob a perspectiva do chamador, independentemente de o e-mail já estar cadastrado — o
 * resultado real é comunicado apenas por e-mail.
 */
@Service
@RequiredArgsConstructor
public class RegisterCustomerService implements RegisterCustomerUseCase {

  private final CustomerRepositoryPort customerRepository;
  private final PasswordEncoderPort passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;
  private final VerificationTokenIssuer verificationTokenIssuer;

  /**
   * Cadastra um cliente, ou notifica silenciosamente o titular existente caso o e-mail já esteja
   * registrado.
   *
   * <p>Para um novo e-mail, a senha é codificada, o cliente é salvo em ativação pendente, um código
   * de ativação é emitido e um {@link OtpIssuedEvent} é publicado. Para um e-mail já registrado, um
   * {@link DuplicateRegistrationAttemptedEvent} é publicado e o método retorna normalmente. Ambos
   * os cenários são idênticos para o chamador, evitando enumeração de usuários.
   *
   * @param name        nome completo do cliente
   * @param email       endereço de e-mail do cliente
   * @param rawPassword senha em texto claro escolhida pelo cliente
   * @param birthDate   data de nascimento do cliente
   * @param photoUrl    URL pública da foto do cliente, podendo ser {@code null}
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
