package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.factory.AuthenticatedPrincipalFactory;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateAccountUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import br.com.leao.gabriel.omnibus.identity.event.CustomerRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trata a ativação de contas de clientes e a emissão do token de acesso.
 */
@Service
@RequiredArgsConstructor
public class ActivateAccountService implements ActivateAccountUseCase {

  private final OtpVerifier otpVerifier;
  private final CustomerRepositoryPort customerRepository;
  private final JwtTokenIssuerPort tokenIssuer;
  private final AuthenticatedPrincipalFactory principalFactory;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * Ativa uma conta de cliente e emite um token de acesso.
   *
   * @param email endereço de e-mail do cliente
   * @param code  código de ativação informado
   * @return um token de acesso assinado
   */
  @Override
  @Transactional(
      noRollbackFor = {
        InvalidVerificationCodeException.class,
        VerificationAttemptsExceededException.class
      })
  public String execute(String email, String code) {

    var customer = otpVerifier.verify(email, code, TokenType.ACCOUNT_ACTIVATION);
    var activatedCustomer = customerRepository.save(customer.activate());
    eventPublisher.publishEvent(
        new CustomerRegisteredEvent(activatedCustomer.getEmail(), activatedCustomer.getName()));

    return tokenIssuer.issueAccessToken(principalFactory.forCustomer(activatedCustomer));
  }
}
